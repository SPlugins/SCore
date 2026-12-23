package com.ssomar.score.utils.compat;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.Sound;

import java.lang.reflect.Method;

/**
 * Sounds of the Paper data components. Up to 26.3 they are read and written as an adventure {@link Key},
 * from 26.4 as a Bukkit {@link Sound}. SCore is built against the 26.3 API, so both are reached by reflection,
 * through the public API interface given by the caller.
 */
public final class DataComponentSounds {

    private DataComponentSounds() {
    }

    public static void set(Class<?> builderType, Object builder, String name, Sound sound) throws ReflectiveOperationException {
        for (Method method : builderType.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != 1) continue;
            boolean takesKey = Key.class.isAssignableFrom(method.getParameterTypes()[0]);
            method.invoke(builder, takesKey ? sound.key() : sound);
            return;
        }
        throw new NoSuchMethodException(builderType.getName() + "#" + name);
    }

    /** The key of the sound returned by the getter, or null if the component has none. */
    public static Key get(Class<?> componentType, Object component, String name) {
        try {
            Object value = componentType.getMethod(name).invoke(component);
            return value == null ? null : ((Keyed) value).key();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(componentType.getName() + "#" + name, e);
        }
    }

    /** {@code ConsumeEffect.playSoundConsumeEffect(sound)}, whatever type this server takes. */
    public static Object playSoundConsumeEffect(Class<?> consumeEffectType, Sound sound) throws ReflectiveOperationException {
        for (Method method : consumeEffectType.getMethods()) {
            if (!method.getName().equals("playSoundConsumeEffect") || method.getParameterCount() != 1) continue;
            boolean takesKey = Key.class.isAssignableFrom(method.getParameterTypes()[0]);
            return method.invoke(null, takesKey ? sound.key() : sound);
        }
        throw new NoSuchMethodException(consumeEffectType.getName() + "#playSoundConsumeEffect");
    }
}
