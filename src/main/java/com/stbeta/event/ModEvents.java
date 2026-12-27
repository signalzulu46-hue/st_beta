package com.stbeta.event;

import com.stbeta.StBetaMod;
import com.stbeta.init.ModItems;
import com.stbeta.item.LaserGunItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID)
public class ModEvents {

    // Orsde: sol = silah, sag = kirmizi cekirdek  ->  silah %100 dolar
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
        }
    }

    // Cekirdek 3 kullanimlik: sonuc alininca bir kullanim eksilmis cekirdegi geri ver
    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        ItemStack right = event.getRight();
        if (event.getOutput().getItem() instanceof LaserGunItem && right.is(ModItems.KIRMIZI_CEKIRDEK.get())) {
            int used = right.getDamageValue() + 1;
            if (used < right.getMaxDamage()) {
                ItemStack back = right.copy();
                back.setCount(1);
                back.setDamageValue(used);
                ItemHandlerHelper.giveItemToPlayer(event.getEntity(), back);
            }
        }
    }
}
