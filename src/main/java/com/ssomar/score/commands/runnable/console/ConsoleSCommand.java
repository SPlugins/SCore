package com.ssomar.score.commands.runnable.console;

import com.ssomar.score.commands.runnable.SCommandToExec;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public interface ConsoleSCommand {

    /**
     * Executes code when this custom command is called from the console commands.
     * @param launcher the one who triggered the activator, <code>null</code> if there is none (most of the time for console commands)
     * @param sCommandToExec
     */
    void run(@Nullable Player launcher, SCommandToExec sCommandToExec);
}
