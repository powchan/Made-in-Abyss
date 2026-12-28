package dev.deepwell;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

/** Short positional cues. Spoken warnings and the visual wind-up still work at zero volume. */
public final class ExpeditionSounds {
    private ExpeditionSounds(){}
    public static final SoundEvent PEEP=cue("peep");
    public static final SoundEvent SIGNAL=cue("signal");
    public static final SoundEvent RESONANCE=cue("resonance");
    public static final SoundEvent TALONS=cue("talons");
    public static final SoundEvent WINGS=cue("wings");
    public static final SoundEvent SHELL=cue("shell");
    public static final SoundEvent BELLOW=cue("bellow");
    public static final SoundEvent QUILLS=cue("quills");
    private static SoundEvent cue(String name){
        var id=Deepwell.id(name);
        return Registry.register(Registries.SOUND_EVENT,id,SoundEvent.of(id));
    }
    public static void init(){}
}
