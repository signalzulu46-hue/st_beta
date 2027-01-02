package com.stbeta.item;

import com.stbeta.jetpack.JetpackAnimContext;
import com.stbeta.jetpack.JetpackData;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class JetpackItem extends Item implements GeoItem {

    public static final String FUEL_TAG = "st_beta_fuel";
    public static final String LEFT_TAG = "st_beta_left_gun";
    public static final String RIGHT_TAG = "st_beta_right_gun";
    public static final float MAX_FUEL = 100.0F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private BlockEntityWithoutLevelRenderer renderer;

    public JetpackItem(Properties properties) {
        super(properties);
    }

    // ---------------- yakit ----------------
    public static float getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(FUEL_TAG)) {
            return MAX_FUEL; // yeni jetpack dolu gelir
        }
        return Mth.clamp(tag.getFloat(FUEL_TAG), 0.0F, MAX_FUEL);
    }

    public static void setFuel(ItemStack stack, float value) {
        stack.getOrCreateTag().putFloat(FUEL_TAG, Mth.clamp(value, 0.0F, MAX_FUEL));
    }

    // ---------------- takili lazerler ----------------
    public static ItemStack getMounted(ItemStack jet, boolean right) {
        CompoundTag tag = jet.getTag();
        String key = right ? RIGHT_TAG : LEFT_TAG;
        if (tag == null || !tag.contains(key, 10)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound(key));
    }

    public static void setMounted(ItemStack jet, boolean right, ItemStack gun) {
        CompoundTag tag = jet.getOrCreateTag();
        String key = right ? RIGHT_TAG : LEFT_TAG;
        if (gun.isEmpty()) {
            tag.remove(key);
        } else {
            tag.put(key, gun.save(new CompoundTag()));
        }
    }

    // ---------------- envanter cubugu ve bilgi ----------------
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFuel(stack) < MAX_FUEL;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getFuel(stack) / MAX_FUEL);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x40C0FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.st_beta.jetpack_fuel", Math.round(getFuel(stack))));
        ItemStack left = getMounted(stack, false);
        ItemStack right = getMounted(stack, true);
        if (!left.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.st_beta.jetpack_left", Math.round(LaserGunItem.getEnergy(left))));
        }
        if (!right.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.st_beta.jetpack_right", Math.round(LaserGunItem.getEnergy(right))));
        }
        tooltip.add(Component.translatable("tooltip.st_beta.jetpack_hint"));
    }

    // ---------------- giy / lazerleri sok (sag tik veya sol tik) ----------------
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                JetpackData.unmountAll(sp, stack);
            } else {
                JetpackData.equipFromHand(sp, hand);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) {
            InteractionHand hand = stack == sp.getMainHandItem() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            if (sp.isShiftKeyDown()) {
                JetpackData.unmountAll(sp, stack);
            } else {
                JetpackData.equipFromHand(sp, hand);
            }
            return true;
        }
        return false;
    }

    // ---------------- GeckoLib ----------------
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new JetpackRenderer();
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, state ->
                state.setAndContinue(RawAnimation.begin().thenLoop(JetpackAnimContext.flying ? "fly" : "idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
