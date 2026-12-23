package com.ssomar.score.features.custom.hiders;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

/**
 * Paper data-component logic for {@link Hiders}. Kept in its own class so Hiders can load on servers without the
 * Paper data-component API (e.g. 1.8.8): only call this after checking 26.4+ and Paper.
 * <p>
 * SCore is built against the 26.3 API, which has no TooltipDisplay#splitLines, so it is read and written by reflection.
 */
public class HidersPaper {

    /**
     * Sets the tooltip_display split_lines flag so long lore lines are kept ({@code keep}) or split.
     * Items without the option are not touched (the client default is to split).
     */
    public static void applyKeepLongLoreLines(ItemStack item, boolean keep) {
        try {
            TooltipDisplay current = item.hasData(DataComponentTypes.TOOLTIP_DISPLAY)
                    ? item.getData(DataComponentTypes.TOOLTIP_DISPLAY) : null;
            boolean currentlyKept = current != null && !splitLines(current);
            if (keep == currentlyKept) return;
            TooltipDisplay.Builder builder = TooltipDisplay.tooltipDisplay();
            if (current != null) builder.hideTooltip(current.hideTooltip()).hiddenComponents(current.hiddenComponents());
            Method m = builder.getClass().getMethod("splitLines", boolean.class);
            m.setAccessible(true);
            m.invoke(builder, !keep);
            item.setData(DataComponentTypes.TOOLTIP_DISPLAY, builder.build());
        } catch (Throwable ignored) {
            // API without split_lines: nothing to do
        }
    }

    /**
     * Returns true if the item's tooltip_display has split_lines: false (long lore lines are kept).
     */
    public static boolean isKeepingLongLoreLines(ItemStack item) {
        if (!item.hasData(DataComponentTypes.TOOLTIP_DISPLAY)) return false;
        try {
            return !splitLines(item.getData(DataComponentTypes.TOOLTIP_DISPLAY));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Reads TooltipDisplay#splitLines by reflection.
     */
    private static boolean splitLines(TooltipDisplay display) throws Exception {
        Method m = display.getClass().getMethod("splitLines");
        m.setAccessible(true);
        return (Boolean) m.invoke(display);
    }
}
