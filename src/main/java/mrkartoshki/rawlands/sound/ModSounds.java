package mrkartoshki.rawlands.sound;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    private static final String namespace = "rawlands";

    public static final SoundEvent MUSIC_DEAD_FOREST = registerSound(namespace, "music.dead_forest");
    public static final SoundEvent AMBIENT_ABYSSAL_TRENCHES = registerSound(namespace, "ambient.abyssal_trenches");

    public static final SoundEvent RAVEN_AMBIENT = registerSound(namespace, "entity.raven.ambient");
    public static final SoundEvent RAVEN_DISTANT = registerSound(namespace, "entity.raven.distant");
    public static final SoundEvent RAVEN_FLIGHT_CALL = registerSound(namespace, "entity.raven.flight_call");
    public static final SoundEvent RAVEN_WING_BURST = registerSound(namespace, "entity.raven.wing_burst");

    public static void init () {
    }
    public static SoundEvent registerSound (String ns, String path) {
        SoundEvent temp = Registry.register(
                BuiltInRegistries.SOUND_EVENT,
                Identifier.fromNamespaceAndPath(ns, path),
                SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(ns, path))
        );

        return temp;
    }
}
