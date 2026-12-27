package com.stbeta.init;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ModItems.MOD_ID);

    // Kirmizi maden: sadece Nether'da olusur, sadece netherite kazma ile kirilir
    public static final RegistryObject<Block> KIRMIZI_MADEN = BLOCKS.register("kirmizi_maden",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NETHER)
                    .strength(30.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.NETHER_ORE),
                    UniformInt.of(4, 8)));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
