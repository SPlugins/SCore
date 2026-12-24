package com.ssomar.score.commands.runnable.player.commands;

import com.ssomar.score.commands.runnable.CommandSetting;
import com.ssomar.score.commands.runnable.SCommandToExec;
import com.ssomar.score.commands.runnable.player.PlayerCommand;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/* Paper only: opens a virtual workstation, like OPEN_ANVIL and OPEN_WORKBENCH */
public class OpenWorkstation extends PlayerCommand {

    public OpenWorkstation() {
        CommandSetting type = new CommandSetting("type", 0, String.class, "GRINDSTONE");
        List<CommandSetting> settings = getSettings();
        settings.add(type);
        setNewSettingsMode(true);
    }

    @Override
    public void run(Player p, Player receiver, SCommandToExec sCommandToExec) {
        String type = (String) sCommandToExec.getSettingValue("type");
        if (type == null) return;

        switch (type.toUpperCase()) {
            case "GRINDSTONE":
                receiver.openGrindstone(null, true);
                break;
            case "STONECUTTER":
                receiver.openStonecutter(null, true);
                break;
            case "LOOM":
                receiver.openLoom(null, true);
                break;
            case "SMITHING_TABLE":
                receiver.openSmithingTable(null, true);
                break;
            case "CARTOGRAPHY_TABLE":
                receiver.openCartographyTable(null, true);
                break;
            default:
                break;
        }
    }

    @Override
    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        names.add("OPEN_WORKSTATION");
        return names;
    }

    @Override
    public String getTemplate() {
        return "OPEN_WORKSTATION type:GRINDSTONE";
    }

    @Override
    public ChatColor getColor() {
        return null;
    }

    @Override
    public ChatColor getExtraColor() {
        return null;
    }
}
