package com.ssomar.score.utils.backward_compatibility;

import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;

import java.lang.reflect.Method;

/**
 * Calls on {@code InventoryView} that work on every server version.
 * <p>
 * {@code org.bukkit.inventory.InventoryView} is an abstract class up to 1.20.6 and an interface from 1.21. SCore is compiled
 * against the interface, so a direct call such as {@code player.getOpenInventory().getTopInventory()} is an
 * {@code invokeinterface} that throws {@code IncompatibleClassChangeError} on 1.8 - 1.20.6. These helpers call the method by
 * reflection on the object instead. In an inventory event, prefer {@code event.getInventory()} (the top inventory), which
 * needs no view at all.
 */
public final class InventoryViewUtils {

    private static volatile Method topInventory;

    private InventoryViewUtils() {
    }

    /** The top inventory of what the player has open (their crafting grid when nothing is open), or null. */
    public static Inventory getTopInventory(HumanEntity player) {
        Object view;
        try {
            view = player.getOpenInventory();
        } catch (Throwable t) {
            return null;
        }
        if (view == null) return null;
        try {
            Method m = topInventory;
            if (m == null) {
                m = view.getClass().getMethod("getTopInventory");
                m.setAccessible(true);
                topInventory = m;
            }
            return (Inventory) m.invoke(view);
        } catch (Throwable t) {
            return null;
        }
    }
}
