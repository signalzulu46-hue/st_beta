package com.stbeta;

import com.stbeta.client.ClientArmEvents;
import com.stbeta.init.ModBlocks;
import com.stbeta.init.ModCreativeTabs;
import com.stbeta.init.ModItems;
import com.stbeta.init.ModSounds;
import com.stbeta.network.ModNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(StBetaMod.MOD_ID)
public class StBetaMod {

    public static final String MOD_ID = "st_beta";

    public StBetaMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        GeckoLib.initialize();
        ModNetwork.register();
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModSounds.register(modEventBus);

        // Zombi kol pozunu oyun acilirken olustur (gec olusturulursa oyun coker)
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientArmEvents.init());
    }
}
