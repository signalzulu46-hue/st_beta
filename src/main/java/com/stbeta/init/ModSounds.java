package com.stbeta.init;

import com.stbeta.StBetaMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, StBetaMod.MOD_ID);

    public static final RegistryObject<SoundEvent> LAZER_DOLDURMA = register("lazer_doldurma");
    public static final RegistryObject<SoundEvent> LAZER_ATES = register("lazer_ates");
    public static final RegistryObject<SoundEvent> LAZER_EKLEME = register("lazer_ekleme");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(
                        new ResourceLocation(StBetaMod.MOD_ID, name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}