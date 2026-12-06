package com.stbeta.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "st_beta", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientArmEvents {

    // Çökme yarataneski ArmPose overrides kaldırıldı.
    // GeckoLib kendi renderer yapısı üzerinden modeli güvenle çekecektir.

    @SubscribeEvent
    public static void onClientSetup(RegisterClientReloadListenersEvent event) {
        // İstemci tarafı hazırlıkları
    }
}

