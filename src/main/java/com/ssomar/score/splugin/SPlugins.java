package com.ssomar.score.splugin;

import org.bukkit.plugin.Plugin;

/**
 * The SPlugin of a plugin of the suite.
 *
 * <p>Since 2026-11-30 the main classes of our plugins no longer implement SPlugin: they must load when SCore is missing,
 * to explain it and download SCore (ScoreGate). Their SPlugin is the singleton {@code S<MainClass>.get()} of the same
 * package (com.ssomar.executableitems.SExecutableItems...). Older releases, whose main class is the SPlugin, still work.
 */
public final class SPlugins {

    private SPlugins() {
    }

    public static SPlugin of(Plugin plugin) {
        if (plugin instanceof SPlugin) return (SPlugin) plugin;
        Class<?> main = plugin.getClass();
        String name = main.getPackage().getName() + ".S" + main.getSimpleName();
        try {
            Class<?> c = Class.forName(name, true, main.getClassLoader());
            return (SPlugin) c.getMethod("get").invoke(null);
        } catch (ReflectiveOperationException | ClassCastException e) {
            throw new IllegalStateException("No SPlugin found for " + plugin.getName() + " (" + name + ".get())", e);
        }
    }
}
