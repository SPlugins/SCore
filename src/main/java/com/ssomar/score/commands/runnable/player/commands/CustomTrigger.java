package com.ssomar.score.commands.runnable.player.commands;

import com.ssomar.executableblocks.executableblocks.placedblocks.ExecutableBlocksPlacedManager;
import com.ssomar.executableitems.listeners.EventsManager;
import com.ssomar.score.SCore;
import com.ssomar.score.SsomarDev;
import com.ssomar.score.api.executableblocks.config.placed.ExecutableBlockPlacedInterface;
import com.ssomar.score.commands.runnable.CommandSetting;
import com.ssomar.score.commands.runnable.SCommand;
import com.ssomar.score.commands.runnable.SCommandToExec;
import com.ssomar.score.commands.runnable.block.BlockSCommand;
import com.ssomar.score.commands.runnable.entity.EntitySCommand;
import com.ssomar.score.commands.runnable.item.ItemSCommand;
import com.ssomar.score.commands.runnable.player.PlayerSCommand;
import com.ssomar.score.sobject.sactivator.EventInfo;
import com.ssomar.score.sobject.sactivator.OptionGlobal;
import com.ssomar.score.usedapi.AllWorldManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class CustomTrigger extends SCommand implements PlayerSCommand, EntitySCommand, BlockSCommand, ItemSCommand {

    public CustomTrigger() {
        CommandSetting triggerName = new CommandSetting("triggerName", -1, String.class, "");
        CommandSetting plugin = new CommandSetting("plugin", -1, String.class, "");
        CommandSetting player = new CommandSetting("player", -1, String.class, "");
        CommandSetting slot = new CommandSetting("slot", -1, Integer.class, -1);
        CommandSetting block = new CommandSetting("block", -1, String.class, "");
        List<CommandSetting> settings = getSettings();
        settings.add(triggerName);
        settings.add(plugin);
        settings.add(player);
        settings.add(slot);
        settings.add(block);
        setNewSettingsMode(true);
    }

    @Override
    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        names.add("CUSTOM_TRIGGER");
        return names;
    }

    @Override
    public String getTemplate() {
        return "CUSTOM_TRIGGER triggerName:myTriggerName plugin:EI player:myPlayer slot:3 block:world,12,-23,56";
    }

    @Override
    public ChatColor getColor() {
        return null;
    }

    @Override
    public ChatColor getExtraColor() {
        return null;
    }

    @Override
    public String getWikiLink() {
        return null;
    }

    /**
     * Run method via PlayerCommands
     * @param launcher the one who executed the command
     * @param receiver the victim of the command
     * @param sCommandToExec
     */
    @Override
    public void run(@Nullable Player launcher, Player receiver, SCommandToExec sCommandToExec) {
        runCustomTrigger(sCommandToExec, receiver, null);
    }

    /**
     * Run method via BlockCommands
     * @param p
     * @param block
     * @param sCommandToExec
     */
    @Override
    public void run(@Nullable Player p, @NotNull Block block, SCommandToExec sCommandToExec) {
        runCustomTrigger(sCommandToExec, p, block);
    }

    /**
     * Run method via EntityCommands
     * @param p (The user of the item)
     * @param entity (The victim of the command. Typecast it to player via (Player) when needed. Check spigot api for the finer details)
     * @param sCommandToExec (The list of arguments after the custom command)
     */
    @Override
    public void run(Player p, Entity entity, SCommandToExec sCommandToExec) {
        runCustomTrigger(sCommandToExec, p, null);
    }

    /**
     * Run method via ItemCommands
     * @param launcher
     * @param item
     * @param sCommandToExec
     */
    @Override
    public void run(@Nullable Player launcher, ItemStack item, SCommandToExec sCommandToExec) {
        runCustomTrigger(sCommandToExec, launcher, null);
    }

    private void runCustomTrigger(SCommandToExec sCommandToExec, Player launcher, Block block) {
        switch (((String) sCommandToExec.getSettingValue("plugin")).toUpperCase()) {
            case "EI":
                runEITask(sCommandToExec, launcher);
                break;
            case "EB":
                runEBTask(sCommandToExec, block);
                break;
            case "EE":
                runEETask(sCommandToExec);
                break;
            default:
                break;
        }
    }

    /**
     * Attempts to resolve the {@link Player} through the passed player name from the <code>player</code> arg of <code>CUSTOM_TRIGGER</code>
     * first. If it fails, it will return a <code>null</code> {@link Player}.
     * <br/><br/>
     * If the <code>player</code> arg value is empty, it will use the Player information provided by the custom command executor (ex: PlayerCommands,
     * BlockCommands) and may return null.
     * @param launcherDetails {@link Player} object provided by command executors (ex: PlayerCommands, BlockCommands)
     * @param passedPlayerName string value provided by <code>player</code> arg of <code>CUSTOM_TRIGGER</code>
     * @return valid {@link Player} object, otherwise <code>null</code>
     */
    private @Nullable Player resolvePlayerObject(Player launcherDetails, String passedPlayerName) {
        // if passedPlayerName is not empty
        if (!passedPlayerName.isEmpty()) return Bukkit.getPlayer(passedPlayerName);

        // if passedPlayerName is empty
        return launcherDetails;
    }

    /**
     * This method is used to run ExecutableItem's custom triggers. Copypasted from ExecutableItem's run-custom-trigger logic with some parts such as argument extractors excluded
     */
    private void runEITask(SCommandToExec sCommandToExec, Player launcher) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("triggerName")).split(","));
        Optional<Player> player1 = Optional.ofNullable(resolvePlayerObject(launcher, (String) sCommandToExec.getSettingValue("player")));
        Optional<Integer> slot = Optional.of((int) sCommandToExec.getSettingValue("slot"));

        Map<String, String> otherArgs = new HashMap<>();

        // setting up eInfo setPlchsolders
        otherArgs.put("%all_args%", String.valueOf(sCommandToExec.getOtherArgs()));
        for (int i = 0; i < sCommandToExec.getOtherArgs().size(); i++) {
            otherArgs.put("%arg" + i + "%", sCommandToExec.getOtherArgs().get(i));
        }

        EventInfo eInfo = new EventInfo(null);
        eInfo.setOption(OptionGlobal.CUSTOM_TRIGGER);
        eInfo.setWhitelistActivatorsId(trigger);
        eInfo.setPlaceholders(otherArgs);

        if (player1.isPresent()) {
            eInfo.setPlayer(player1);
            if (slot.isPresent()) {
                int realSlot = slot.get();
                ItemStack item = null;
                if (realSlot == -1) {
                    realSlot = player1.get().getInventory().getHeldItemSlot();
                }
                item = player1.get().getInventory().getItem(realSlot);
                EventsManager.getInstance().activeOptionForPlayerForItemStack(player1.get(), item, realSlot, eInfo);
            }
        } else EventsManager.getInstance().activeOptionAllPlayer(eInfo);
    }

    /**
     * Attempts to resolve the {@link Location} through the passed location string from the <code>block</code> arg of <code>CUSTOM_TRIGGER</code>
     * first. If it fails (not formatted as <code>world,x,y,z</code> or the world cannot be found), it will return an empty {@link Optional}.
     * <br/><br/>
     * If the <code>block</code> arg value is empty, it will use the location of the Block provided by the custom command executor (ex: BlockCommands).
     * @param providedBlock {@link Block} object provided by command executors (ex: BlockCommands)
     * @param blockStr string value provided by <code>block</code> arg of <code>CUSTOM_TRIGGER</code>, formatted <code>world,x,y,z</code>
     * @return {@link Optional} containing the resolved {@link Location}, otherwise an empty {@link Optional}
     */
    private Optional<Location> resolveBlockLocation(Block providedBlock, String blockStr) {
        if (!blockStr.isEmpty()) {
            try {
                Optional<Location> loc = Optional.empty();
                String[] block = blockStr.split(",");
                if (block.length == 4) {
                    World world = AllWorldManager.getWorld(block[0]).orElseGet(() -> Bukkit.getWorld(block[0]));
                    if (world != null) {
                        double x = Double.parseDouble(block[1]);
                        double y = Double.parseDouble(block[2]);
                        double z = Double.parseDouble(block[3]);
                        loc = Optional.of(new Location(world, x, y, z));
                        SsomarDev.testMsg(">> run trigger Location: " + loc.get().toString(), true);
                    }
                }
                return loc;
            } catch (Exception e) {
                SCore.plugin.getLogger().info("Invalid location details provided while executing CUSTOM_TRIGGER. Please double check your CUSTOM_TRIGGER custom command's block arg.");
                return Optional.empty();
            }
        } else {
            return Optional.ofNullable(providedBlock).map(Block::getLocation);
        }
    }

    /**
     * This method is used to run ExecutableBlock's custom triggers. Copypasted from ExecutableBlock's run-custom-trigger logic with some parts such as argument extractors excluded
     */
    private void runEBTask(SCommandToExec sCommandToExec, Block block) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("triggerName")).split(","));
        Optional<Location> loc = resolveBlockLocation(block, (String) sCommandToExec.getSettingValue("block"));

        Map<String, String> otherArgs = new HashMap<>();
        otherArgs.put("%all_args%", String.valueOf(sCommandToExec.getOtherArgs()));
        for (int i = 0; i < sCommandToExec.getOtherArgs().size(); i++) {
            otherArgs.put("%arg" + i + "%", sCommandToExec.getOtherArgs().get(i));
        }

        EventInfo eInfo = new EventInfo(null);
        eInfo.setOption(OptionGlobal.CUSTOM_TRIGGER);
        eInfo.setWhitelistActivatorsId(trigger);
        eInfo.setPlaceholders(otherArgs);

        if(loc.isPresent()) {
            Optional<ExecutableBlockPlacedInterface> eBPOpt = ExecutableBlocksPlacedManager.getInstance().getExecutableBlockPlaced(loc.get().getBlock());
            if (!eBPOpt.isPresent()) return;
            ExecutableBlockPlacedInterface eBP = eBPOpt.get();
            com.ssomar.executableblocks.events.EventsManager.getInstance().activeOption(eBP, eInfo);
        }
        else com.ssomar.executableblocks.events.EventsManager.getInstance().activeOptionAllEBP(eInfo);
    }

    private void runEETask(SCommandToExec sCommandToExec) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("triggerName")).split(","));
        Map<String, String> otherArgs = new HashMap<>();
        otherArgs.put("%all_args%", String.valueOf(sCommandToExec.getOtherArgs()));
        for (int i = 0; i < sCommandToExec.getOtherArgs().size(); i++) {
            otherArgs.put("%arg" + i + "%", sCommandToExec.getOtherArgs().get(i));
        }
        EventInfo eInfo = new EventInfo(null);
        eInfo.setOption(OptionGlobal.CUSTOM_TRIGGER);
        eInfo.setWhitelistActivatorsId(trigger);
        eInfo.setPlaceholders(otherArgs);

        com.ssomar.executableevents.events.EventsManager.getInstance().activeOption(eInfo);
    }

}
