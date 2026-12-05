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

    public static final RegistryObject<SoundEvent> LAZER_EKLEME = reg("lazer_ekleme");
    public static final RegistryObject<SoundEvent> LAZER_DOLDURMA = reg("lazer_doldurma");
    public static final RegistryObject<SoundEvent> LAZER_ATES = reg("lazer_ates");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(StBetaMod.MOD_ID, name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}

