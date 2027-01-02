package com.stbeta.init;

import com.stbeta.item.JetpackItem;
import com.stbeta.item.LaserGunItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final String MOD_ID = "st_beta";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> SILAH = ITEMS.register("silah",
            () -> new LaserGunItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> JETPACK = ITEMS.register("jetpack",
            () -> new JetpackItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> KIRMIZI_MADEN = ITEMS.register("kirmizi_maden",
            () -> new BlockItem(ModBlocks.KIRMIZI_MADEN.get(), new Item.Properties()));

    // Maden kirilinca duser
    public static final RegistryObject<Item> KIRMIZI_KRISTAL = ITEMS.register("kirmizi_kristal",
            () -> new Item(new Item.Properties()));

    // 3 kullanimlik enerji cekirdegi (orsde silahi doldurur)
    public static final RegistryObject<Item> KIRMIZI_CEKIRDEK = ITEMS.register("kirmizi_cekirdek",
            () -> new Item(new Item.Properties().durability(3)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
