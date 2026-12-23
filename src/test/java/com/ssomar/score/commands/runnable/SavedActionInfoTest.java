package com.ssomar.score.commands.runnable;

import org.junit.jupiter.api.Test;

import java.io.ObjectStreamClass;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SavedActionInfoTest {

    /* A server without ExecutableItems, or one where it is already disabled: none of its classes can be loaded */
    private static final class WithoutExecutableItems extends URLClassLoader {
        WithoutExecutableItems(URL classes) {
            super(new URL[]{classes}, SavedActionInfoTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("com.ssomar.executableitems.")) throw new ClassNotFoundException(name);
            if (!name.startsWith("com.ssomar.score.")) return super.loadClass(name, resolve);
            Class<?> loaded = findLoadedClass(name);
            return loaded != null ? loaded : findClass(name);
        }
    }

    @Test
    public void savedWithoutExecutableItems() throws Exception {
        URL classes = SavedActionInfo.class.getProtectionDomain().getCodeSource().getLocation();
        try (WithoutExecutableItems loader = new WithoutExecutableItems(classes)) {
            Class<?> saved = loader.loadClass("com.ssomar.score.commands.runnable.SavedActionInfo");
            /* What ObjectOutputStream does before writing the first instance */
            assertDoesNotThrow(() -> ObjectStreamClass.lookup(saved));
        }
    }

    @Test
    public void everySavedFieldOfActionInfoIsCopied() {
        Set<String> copied = new HashSet<>();
        for (Field f : SavedActionInfo.class.getDeclaredFields()) copied.add(f.getName());
        for (Field f : ActionInfo.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || Modifier.isTransient(f.getModifiers())) continue;
            assertTrue(copied.contains(f.getName()), "ActionInfo." + f.getName() + " is missing from SavedActionInfo");
        }
    }
}
