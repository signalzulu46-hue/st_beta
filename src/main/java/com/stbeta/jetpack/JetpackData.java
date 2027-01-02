package com.stbeta.jetpack;

import com.stbeta.item.JetpackItem;
import com.stbeta.network.ModNetwork;
import com.stbeta.network.SyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Oyuncunun giydigi jetpack (ozel yuva). Sunucuda oyuncu verisine kaydedilir, istemciye senkronlanir.
public final class JetpackData {

    public static final String KEY = "st_beta_jetpack";

    private static final Map<UUID, ItemStack> SERVER = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();
    // istemci: varlik numarasi -> giyilen jetpack
    public static final Map<Integer, ItemStack> CLIENT = new HashMap<>();

    private JetpackData() {
    }

    public static ItemStack getWorn(Player p) {
        if (p.level().isClientSide) {
            return CLIENT.getOrDefault(p.getId(), ItemStack.EMPTY);
        }
        ItemStack s = SERVER.get(p.getUUID());
        if (s == null) {
            CompoundTag t = p.getPersistentData();
            s = t.contains(KEY, 10) ? ItemStack.of(t.getCompound(KEY)) : ItemStack.EMPTY;
            SERVER.put(p.getUUID(), s);
        }
        return s;
    }

    public static void setWorn(ServerPlayer p, ItemStack stack) {
        SERVER.put(p.getUUID(), stack);
        DIRTY.remove(p.getUUID());
        flush(p);
        sync(p);
    }

    public static void markDirty(ServerPlayer p) {
        DIRTY.add(p.getUUID());
    }

    public static boolean consumeDirty(ServerPlayer p) {
        return DIRTY.remove(p.getUUID());
    }

    public static void flush(ServerPlayer p) {
        ItemStack s = SERVER.get(p.getUUID());
        if (s == null) {
            return;
        }
        CompoundTag t = p.getPersistentData();
        if (s.isEmpty()) {
            t.remove(KEY);
        } else {
            t.put(KEY, s.save(new CompoundTag()));
        }
    }

    public static void invalidate(UUID id) {
        SERVER.remove(id);
        DIRTY.remove(id);
    }

    public static void clearServer() {
        SERVER.clear();
        DIRTY.clear();
    }

    // Oyuncuya ve onu gorenlere gonder
    public static void sync(ServerPlayer p) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new SyncPacket(p.getId(), getWorn(p).copy()));
    }

    // Belirli bir oyuncuya (yeni gorene) gonder
    public static void syncTo(ServerPlayer receiver, ServerPlayer target) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                new SyncPacket(target.getId(), getWorn(target).copy()));
    }

    // ---- Envanterdeki yuvaya tiklama (imlecteki esya ile) ----
    public static void handleSlotClick(ServerPlayer sp, boolean shift) {
        AbstractContainerMenu menu = sp.containerMenu;
        ItemStack carried = menu.getCarried();
        ItemStack worn = getWorn(sp);
        if (carried.isEmpty()) {
            if (worn.isEmpty()) {
                return;
            }
            if (shift) {
                ItemStack copy = worn.copy();
                if (sp.getInventory().add(copy)) {
                    setWorn(sp, ItemStack.EMPTY);
                }
            } else {
                menu.setCarried(worn);
                setWorn(sp, ItemStack.EMPTY);
            }
        } else if (carried.getItem() instanceof JetpackItem) {
            if (worn.isEmpty()) {
                setWorn(sp, carried.copy());
                menu.setCarried(ItemStack.EMPTY);
                sp.displayClientMessage(Component.translatable("msg.st_beta.jetpack_on"), true);
            } else {
                ItemStack old = worn;
                setWorn(sp, carried.copy());
                menu.setCarried(old);
            }
        }
        menu.broadcastChanges();
    }

    // ---- Elindeki jetpack'i giy ----
    public static void equipFromHand(ServerPlayer p, InteractionHand hand) {
        ItemStack inHand = p.getItemInHand(hand);
        if (!(inHand.getItem() instanceof JetpackItem)) {
            return;
        }
        if (!getWorn(p).isEmpty()) {
            p.displayClientMessage(Component.translatable("msg.st_beta.slot_full"), true);
            return;
        }
        setWorn(p, inHand.copy());
        p.setItemInHand(hand, ItemStack.EMPTY);
        p.displayClientMessage(Component.translatable("msg.st_beta.jetpack_on"), true);
    }

    // ---- Jetpack'e takili lazerleri sok ----
    public static void unmountAll(ServerPlayer p, ItemStack jet) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            boolean right = i == 1;
            ItemStack gun = JetpackItem.getMounted(jet, right);
            if (!gun.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(p, gun);
                JetpackItem.setMounted(jet, right, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) {
            p.displayClientMessage(Component.translatable("msg.st_beta.unmounted"), true);
        }
    }

    // ---- Elindeki lazeri giyilen jetpack'in borusuna tak (egilip sol tik) ----
    public static boolean tryMountGun(ServerPlayer p, ItemStack gun) {
        ItemStack jet = getWorn(p);
        if (!(jet.getItem() instanceof JetpackItem)) {
            return false;
        }
        InteractionHand hand = gun == p.getMainHandItem() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        boolean right = arm == HumanoidArm.RIGHT;
        if (!JetpackItem.getMounted(jet, right).isEmpty()) {
            p.displayClientMessage(Component.translatable("msg.st_beta.pipe_full"), true);
            return false;
        }
        ItemStack one = gun.copy();
        one.setCount(1);
        JetpackItem.setMounted(jet, right, one);
        p.setItemInHand(hand, ItemStack.EMPTY);
        setWorn(p, jet);
        p.displayClientMessage(Component.translatable("msg.st_beta.mounted"), true);
        return true;
    }
}
