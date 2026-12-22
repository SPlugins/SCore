package com.ssomar.score.commands.runnable;

import com.ssomar.score.features.custom.detailedblocks.DetailedBlocks;
import com.ssomar.score.utils.logging.Debugers;
import com.ssomar.score.utils.placeholders.StringPlaceholder;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;

import java.io.Serializable;
import java.util.UUID;

/**
 * What is written in the database for a delayed command: the saved fields of {@link ActionInfo}, without the class itself.
 * <p>
 * Java serialization loads the type of every field and method parameter of a class, transient ones included. ActionInfo
 * names ExecutableItemObject, so saving it failed (NoClassDefFoundError) on a server without ExecutableItems, and at a
 * stop where that class was not loaded yet (ExecutableItems is disabled before SCore): every delayed command was lost.
 * No field or method of this class may name a type of another plugin.
 */
class SavedActionInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String name;
    private final Integer slot;
    private final boolean isEventFromCustomBreakCommand;
    private final boolean isActionRelatedToDamageEvent;
    private final UUID launcherUUID;
    private final UUID receiverUUID;
    private final int blockLocationX;
    private final int blockLocationY;
    private final int blockLocationZ;
    private final UUID blockLocationWorld;
    private final BlockFace blockFace;
    private final DetailedBlocks detailedBlocks;
    private final Material oldBlockMaterial;
    private final String oldBlockMaterialName;
    private final UUID entityUUID;
    private final ItemStack itemStack;
    private final ItemStack targetItemStack;
    private final boolean silenceOutput;
    private final boolean noPlayerTriggeredTheAction;
    private final StringPlaceholder sp;
    private final int step;
    private final Debugers debugers;

    SavedActionInfo(ActionInfo info) {
        this.name = info.getName();
        this.slot = info.getSlot();
        this.isEventFromCustomBreakCommand = info.isEventFromCustomBreakCommand();
        this.isActionRelatedToDamageEvent = info.isActionRelatedToDamageEvent();
        this.launcherUUID = info.getLauncherUUID();
        this.receiverUUID = info.getReceiverUUID();
        this.blockLocationX = info.getBlockLocationX();
        this.blockLocationY = info.getBlockLocationY();
        this.blockLocationZ = info.getBlockLocationZ();
        this.blockLocationWorld = info.getBlockLocationWorld();
        this.blockFace = info.getBlockFace();
        this.detailedBlocks = info.getDetailedBlocks();
        this.oldBlockMaterial = info.getOldBlockMaterial();
        this.oldBlockMaterialName = info.getOldBlockMaterialName();
        this.entityUUID = info.getEntityUUID();
        this.itemStack = info.getItemStack();
        this.targetItemStack = info.getTargetItemStack();
        this.silenceOutput = info.isSilenceOutput();
        this.noPlayerTriggeredTheAction = info.isNoPlayerTriggeredTheAction();
        this.sp = info.getSp();
        this.step = info.getStep();
        this.debugers = info.getDebugers();
    }

    ActionInfo toActionInfo() {
        ActionInfo info = new ActionInfo(name, sp);
        info.setSlot(slot);
        info.setEventFromCustomBreakCommand(isEventFromCustomBreakCommand);
        info.setActionRelatedToDamageEvent(isActionRelatedToDamageEvent);
        info.setLauncherUUID(launcherUUID);
        info.setReceiverUUID(receiverUUID);
        info.setBlockLocationX(blockLocationX);
        info.setBlockLocationY(blockLocationY);
        info.setBlockLocationZ(blockLocationZ);
        info.setBlockLocationWorld(blockLocationWorld);
        info.setBlockFace(blockFace);
        info.setDetailedBlocks(detailedBlocks);
        info.setOldBlockMaterial(oldBlockMaterial);
        info.setOldBlockMaterialName(oldBlockMaterialName);
        info.setEntityUUID(entityUUID);
        info.setItemStack(itemStack);
        info.setTargetItemStack(targetItemStack);
        info.setSilenceOutput(silenceOutput);
        info.setNoPlayerTriggeredTheAction(noPlayerTriggeredTheAction);
        info.setStep(step);
        info.setDebugers(debugers);
        return info;
    }
}
