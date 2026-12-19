package com.ssomar.score.commands.runnable.util.commands;

import com.ssomar.executableblocks.executableblocks.placedblocks.ExecutableBlocksPlacedManager;
import com.ssomar.executableevents.executableevents.ExecutableEvent;
import com.ssomar.executableevents.executableevents.manager.ExecutableEventsManager;
import com.ssomar.executableitems.listeners.EventsManager;
import com.ssomar.score.SCore;
import com.ssomar.score.SsomarDev;
import com.ssomar.score.api.executableblocks.config.placed.ExecutableBlockPlacedInterface;
import com.ssomar.score.commands.runnable.ActionInfo;
import com.ssomar.score.commands.runnable.CommandSetting;
import com.ssomar.score.commands.runnable.SCommand;
import com.ssomar.score.commands.runnable.SCommandToExec;
import com.ssomar.score.commands.runnable.block.BlockSCommand;
import com.ssomar.score.commands.runnable.console.ConsoleSCommand;
import com.ssomar.score.commands.runnable.entity.EntitySCommand;
import com.ssomar.score.commands.runnable.item.ItemSCommand;
import com.ssomar.score.commands.runnable.player.PlayerSCommand;
import com.ssomar.score.features.custom.activators.activator.SActivator;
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

/**
 * Custom Command version of ExecutableItems', ExecutableBlocks' and ExecutableEvents' custom triggers. This command is
 * used to trigger custom triggers from other plugins (ex: ExecutableItems, ExecutableBlocks, ExecutableEvents).
 */
public class CustomTrigger extends SCommand implements PlayerSCommand, EntitySCommand, BlockSCommand, ItemSCommand, ConsoleSCommand {

    public CustomTrigger() {
        CommandSetting trigger = new CommandSetting("trigger", -1, String.class, "");
        CommandSetting plugin = new CommandSetting("plugin", -1, String.class, "");
        CommandSetting player = new CommandSetting("player", -1, String.class, "");
        CommandSetting slot = new CommandSetting("slot", -1, String.class, "");
        CommandSetting block = new CommandSetting("block", -1, String.class, "");
        CommandSetting event = new CommandSetting("event", -1, String.class, "");
        List<CommandSetting> settings = getSettings();
        settings.add(trigger);
        settings.add(plugin);
        settings.add(player);
        settings.add(slot);
        settings.add(block);
        settings.add(event);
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
        return "CUSTOM_TRIGGER trigger:myTriggerName plugin:EI player:myPlayer slot:3 block:world,12,-23,56 event:myEventId";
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
        runCustomTrigger(sCommandToExec, launcher, null);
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

    /**
     * Run method via ConsoleCommands
     * @param launcher may be null, console commands are mostly run by events without a player
     * @param sCommandToExec
     */
    @Override
    public void run(@Nullable Player launcher, SCommandToExec sCommandToExec) {
        runCustomTrigger(sCommandToExec, launcher, null);
    }

    private void runCustomTrigger(SCommandToExec sCommandToExec, Player launcher, Block block) {
        switch (((String) sCommandToExec.getSettingValue("plugin")).toUpperCase()) {
            // the plugins are optional: their classes must not be loaded when they are not installed
            case "EI":
                if (SCore.hasExecutableItems) runEITask(sCommandToExec, launcher);
                break;
            case "EB":
                if (SCore.hasExecutableBlocks) runEBTask(sCommandToExec, block);
                break;
            case "EE":
                if (SCore.hasExecutableEvents) runEETask(sCommandToExec);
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
     * Attempts to resolve the slot number through the <code>slot</code> arg of <code>CUSTOM_TRIGGER</code> first.
     * <br/><br/>
     * If the <code>slot</code> arg value is empty, it will use the slot of the ExecutableItem that executed the command. If the command was not
     * executed by an ExecutableItem, it will return <code>-1</code>.
     * @param actionInfo {@link ActionInfo} of the executed command
     * @param passedSlot string value provided by <code>slot</code> arg of <code>CUSTOM_TRIGGER</code>
     * @return the resolved slot number, where <code>-1</code> represents the slot of the player's held item
     */
    private int resolveSlotNumber(ActionInfo actionInfo, String passedSlot) {
        // if passedSlot is not empty
        try {
            if (!passedSlot.isEmpty()) return Integer.parseInt(passedSlot);
        } catch (NumberFormatException e) {
            SCore.plugin.getLogger().info("Invalid slot number provided or comma found while executing CUSTOM_TRIGGER. Please double check your CUSTOM_TRIGGER custom command's slot arg.");
            return -1;
        }

        // if passedSlot is empty. Only ExecutableItems gives a real slot, ExecutableBlocks always sets 0
        return actionInfo.getExecutableItem() != null ? actionInfo.getSlot() : -1;
    }

    /**
     * Runs ExecutableItems' custom triggers for the resolved player and slot, or with <code>&lt;all&gt;</code>, for all online players or all the activators' slots.
     */
    private void runEITask(SCommandToExec sCommandToExec, Player launcher) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("trigger")).split(","));
        Optional<Player> player1 = Optional.ofNullable(resolvePlayerObject(launcher, (String) sCommandToExec.getSettingValue("player")));
        String slotStr = (String) sCommandToExec.getSettingValue("slot");

        boolean runOnAllSlots = slotStr.equalsIgnoreCase("<all>");
        boolean runForEveryPlayer = ((String) sCommandToExec.getSettingValue("player")).equalsIgnoreCase("<all>");

        Map<String, String> otherArgs = new HashMap<>();

        // setting up eInfo setPlchsolders
        otherArgs.put("%all_args%", String.join(" ", sCommandToExec.getOtherArgs()));
        for (int i = 0; i < sCommandToExec.getOtherArgs().size(); i++) {
            otherArgs.put("%arg" + i + "%", sCommandToExec.getOtherArgs().get(i));
        }

        EventInfo eInfo = new EventInfo(null);
        eInfo.setOption(OptionGlobal.CUSTOM_TRIGGER);
        eInfo.setWhitelistActivatorsId(trigger);
        eInfo.setPlaceholders(otherArgs);

        // run the custom trigger for the resolved player and slot
        if (player1.isPresent()) {
            eInfo.setPlayer(player1);
            if (runOnAllSlots) {
                EventsManager.getInstance().activeOption(eInfo);
                return;
            }
            // the slot of the ExecutableItem that executed the command is only valid in the inventory of the launcher
            boolean isAnotherPlayer = !player1.get().equals(launcher);
            int realSlot = slotStr.isEmpty() && isAnotherPlayer ? -1 : resolveSlotNumber(sCommandToExec.getActionInfo(), slotStr);
            if (realSlot == -1) realSlot = player1.get().getInventory().getHeldItemSlot();
            ItemStack item = player1.get().getInventory().getItem(realSlot);
            EventsManager.getInstance().activeOptionForPlayerForItemStack(player1.get(), item, realSlot, eInfo);
        } else if (runForEveryPlayer) {
            EventsManager.getInstance().activeOptionAllPlayer(eInfo);
        }
    }

    /**
     * Attempts to resolve the {@link Location} through the passed location string from the <code>block</code> arg of <code>CUSTOM_TRIGGER</code>
     * first. If it fails (not formatted as <code>world,x,y,z</code> or the world cannot be found), it will return an empty {@link Optional}.
     * <br/><br/>
     * If the <code>block</code> arg value is empty, it will use the location of the Block provided by the custom command executor (ex: BlockCommands).
     * If there is no provided Block, it will use the block of the activator that ran the command: the ExecutableBlock itself, or the block an ExecutableItem or
     * ExecutableEvent activator interacted with. If the activator has no block, it will return an empty {@link Optional}.
     * @param providedBlock {@link Block} object provided by command executors (ex: BlockCommands)
     * @param actionInfo {@link ActionInfo} of the executed command, holding the location of the activator's block
     * @param blockStr string value provided by <code>block</code> arg of <code>CUSTOM_TRIGGER</code>, formatted <code>world,x,y,z</code>
     * @return {@link Optional} containing the resolved {@link Location}, otherwise an empty {@link Optional}
     */
    private Optional<Location> resolveBlockLocation(Block providedBlock, ActionInfo actionInfo, String blockStr) {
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
        }

        // if the block arg is empty, use the provided block from the command executor (ex: BlockCommands)
        if (providedBlock != null) return Optional.of(providedBlock.getLocation());

        // the block of the activator that ran the command: the EB itself, or the block an EI or EE activator interacted with.
        // reachable if the command is not executed in block commands but the activator involves a block (ex: ExecutableItem's block activator, ExecutableEvent's block activator)
        if (actionInfo.getBlockLocationWorld() == null) return Optional.empty();
        World world = Bukkit.getWorld(actionInfo.getBlockLocationWorld());
        if (world == null) return Optional.empty();
        return Optional.of(new Location(world, actionInfo.getBlockLocationX(), actionInfo.getBlockLocationY(), actionInfo.getBlockLocationZ()));
    }

    /**
     * Runs ExecutableBlocks' custom triggers on the placed ExecutableBlock at the resolved location, or with <code>&lt;all&gt;</code>, on all placed ExecutableBlocks in loaded chunks.
     */
    private void runEBTask(SCommandToExec sCommandToExec, Block block) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("trigger")).split(","));
        Optional<Location> loc = resolveBlockLocation(block, sCommandToExec.getActionInfo(), (String) sCommandToExec.getSettingValue("block"));

        boolean runOnAllBlocks = ((String) sCommandToExec.getSettingValue("block")).equalsIgnoreCase("<all>");

        Map<String, String> otherArgs = new HashMap<>();
        otherArgs.put("%all_args%", String.join(" ", sCommandToExec.getOtherArgs()));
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
        else if (runOnAllBlocks) {
            com.ssomar.executableblocks.events.EventsManager.getInstance().activeOptionAllEBP(eInfo);
        }
    }

    /**
     * This method is used to run ExecutableEvent's custom triggers. If the <code>event</code> arg value is <code>&lt;all&gt;</code>, the trigger runs in all
     * ExecutableEvents, otherwise only in the ExecutableEvent with that id. If the <code>event</code> arg value is empty, nothing runs.
     */
    private void runEETask(SCommandToExec sCommandToExec) {
        List<String> trigger = Arrays.asList(((String) sCommandToExec.getSettingValue("trigger")).split(","));
        Map<String, String> otherArgs = new HashMap<>();
        otherArgs.put("%all_args%", String.join(" ", sCommandToExec.getOtherArgs()));
        for (int i = 0; i < sCommandToExec.getOtherArgs().size(); i++) {
            otherArgs.put("%arg" + i + "%", sCommandToExec.getOtherArgs().get(i));
        }
        EventInfo eInfo = new EventInfo(null);
        eInfo.setOption(OptionGlobal.CUSTOM_TRIGGER);
        eInfo.setWhitelistActivatorsId(trigger);
        eInfo.setPlaceholders(otherArgs);

        String eventId = (String) sCommandToExec.getSettingValue("event");
        if (!eventId.equalsIgnoreCase("<all>")) {
            Optional<ExecutableEvent> event = ExecutableEventsManager.getInstance().getExecutableEvent(eventId);
            if (!event.isPresent()) return;
            List<SActivator> activators = event.get().getActivators().getActivators(eInfo.getOption(), trigger, new ArrayList<>());
            // an empty whitelist would mean "every ExecutableEvent"
            if (activators.isEmpty()) return;
            eInfo.setWhitelistActivators(activators);
        }

        com.ssomar.executableevents.events.EventsManager.getInstance().activeOption(eInfo);
    }

}
