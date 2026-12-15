package br.codex.parasiteassistant;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sons dos stalkers (as listas de variações ficam em sounds.json). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ParasiteAssistant.MODID);

    public static final RegistryObject<SoundEvent> STALKER_IDLE = sound("stalker_idle");
    public static final RegistryObject<SoundEvent> STALKER_HIT = sound("stalker_hit");
    public static final RegistryObject<SoundEvent> STALKER_DEATH = sound("stalker_death");
    public static final RegistryObject<SoundEvent> STALKER_SCREAM = sound("stalker_scream");
    public static final RegistryObject<SoundEvent> STALKER_STARE = sound("stalker_stare");

    public static final RegistryObject<SoundEvent> UD_CAVE = sound("ud_cave");
    public static final RegistryObject<SoundEvent> UD_CHASE = sound("ud_chase");
    public static final RegistryObject<SoundEvent> UD_HURT = sound("ud_hurt");
    public static final RegistryObject<SoundEvent> UD_DEATH = sound("ud_death");
    public static final RegistryObject<SoundEvent> UD_SPOTTED = sound("ud_spotted");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ParasiteAssistant.MODID, name)));
    }

    public static void register(IEventBus bus) { SOUNDS.register(bus); }

    private ModSounds() { }
}
