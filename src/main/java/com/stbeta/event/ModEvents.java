package com.stbeta.event;

import com.stbeta.StBetaMod;
import com.stbeta.init.ModItems;
import com.stbeta.item.JetpackItem;
import com.stbeta.item.LaserGunItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID)
public class ModEvents {

    // Orsde: silah + kirmizi cekirdek -> silah dolar
    //        jetpack + lav kovasi     -> yakit dolar
    //        jetpack + kirmizi cekirdek -> jetpack'e takili lazerler dolar
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        if (left.getItem() instanceof LaserGunItem && right.is(ModItems.KIRMIZI_CEKIRDEK.get())) {
            if (LaserGunItem.getEnergy(left) >= LaserGunItem.MAX_ENERGY) {
                return; // zaten dolu, cekirdek bosa gitmesin
            }
            ItemStack out = left.copy();
            LaserGunItem.setEnergy(out, LaserGunItem.MAX_ENERGY);
            event.setOutput(out);
            event.setCost(1);
            event.setMaterialCost(1);
            return;
        }

        if (left.getItem() instanceof JetpackItem) {
            if (right.is(Items.LAVA_BUCKET)) {
                if (JetpackItem.getFuel(left) >= JetpackItem.MAX_FUEL) {
                    return;
                }
                ItemStack out = left.copy();
                JetpackItem.setFuel(out, JetpackItem.MAX_FUEL);
                event.setOutput(out);
                event.setCost(1);
                event.setMaterialCost(1);
            } else if (right.is(ModItems.KIRMIZI_CEKIRDEK.get())) {
                ItemStack out = left.copy();
                boolean any = false;
                for (int i = 0; i < 2; i++) {
                    boolean side = i == 1;
                    ItemStack gun = JetpackItem.getMounted(out, side);
                    if (!gun.isEmpty() && LaserGunItem.getEnergy(gun) < LaserGunItem.MAX_ENERGY) {
                        LaserGunItem.setEnergy(gun, LaserGunItem.MAX_ENERGY);
                        JetpackItem.setMounted(out, side, gun);
                        any = true;
                    }
                }
                if (!any) {
                    return;
                }
                event.setOutput(out);
                event.setCost(1);
                event.setMaterialCost(1);
            }
        }
    }

    // Cekirdek 3 kullanimlik: sonuc alininca bir kullanim eksilmis cekirdegi geri ver.
    // Lav kovasi kullanilinca bos kova geri verilir.
    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        ItemStack right = event.getRight();
        ItemStack out = event.getOutput();
        boolean refilled = out.getItem() instanceof LaserGunItem || out.getItem() instanceof JetpackItem;

        if (refilled && right.is(ModItems.KIRMIZI_CEKIRDEK.get())) {
            int used = right.getDamageValue() + 1;
            if (used < right.getMaxDamage()) {
                ItemStack back = right.copy();
                back.setCount(1);
                back.setDamageValue(used);
                ItemHandlerHelper.giveItemToPlayer(event.getEntity(), back);
            }
        }
        if (out.getItem() instanceof JetpackItem && right.is(Items.LAVA_BUCKET)) {
            ItemHandlerHelper.giveItemToPlayer(event.getEntity(), new ItemStack(Items.BUCKET));
        }
    }
}
