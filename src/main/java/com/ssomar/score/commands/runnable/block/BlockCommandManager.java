package com.ssomar.score.commands.runnable.block;

import com.ssomar.score.SCore;
import com.ssomar.score.commands.runnable.CommandManager;
import com.ssomar.score.commands.runnable.SCommand;
import com.ssomar.score.commands.runnable.block.commands.*;
import com.ssomar.score.commands.runnable.block.commands.settempblock.SetTempBlock;
import com.ssomar.score.commands.runnable.player.commands.CustomTrigger;

import java.util.ArrayList;
import java.util.List;

public class BlockCommandManager extends CommandManager<SCommand> {

    private static BlockCommandManager instance;

    public BlockCommandManager() {
        List<SCommand> references = new ArrayList<>();
        references.add(new ApplyBoneMeal());
        references.add(new ContentClear());
        references.add(new ContentAdd());
        references.add(new ContentRemove());
        references.add(new SetBlockPos());
        references.add(new SetBlock());
        references.add(new SetTempBlock());
        references.add(new SetExecutableBlock());
        references.add(new SendMessage());
        references.add(new Explode());
        references.add(new Break());
        references.add(new ChangeBlockType());
        references.add(new DropItem());
        references.add(new DropExecutableItem());
        references.add(new DropExecutableBlock());
        references.add(new InlineMineInCube());
        references.add(new MineInCube());
        references.add(new MineInSphere());
        references.add(new Smelt());
        references.add(new RemoveBlock());
        references.add(new Around());
        references.add(new MobAround());
        references.add(new VeinBreaker());
        references.add(new SilkSpawner());
        references.add(new DrainInCube());
        references.add(new StrikeLightning());
        references.add(new OpMessageBlock());
        references.add(new ConsoleMessageBlock());
        /* No BlockData in 1.12 and less: these commands read/write org.bukkit.block.data.*
         * (the 1.13 "flattening" API) as their core mechanism, so they can't be offered — and
         * their classes must not even be loaded (NoClassDefFoundError) — on 1.12 and older. */
        if (!SCore.is1v12Less()) {
            references.add(new Move());
            references.add(new Launch());
            references.add(new PlantInSquare());
            references.add(new SetTempBlockPos());
            references.add(new PlaceLiquid());
            references.add(new OpenDoor());
            references.add(new FarmInCube());
            references.add(new FertilizeInCube());
            references.add(new SellContent());
            references.add(new CropsGrowthBoost());
        }
        if (!SCore.is1v11Less()) {
            references.add(new Particle());
        }
        references.add(new Nearest());
        references.add(new MobNearest());
        references.add(new If());
        references.add(new CustomTrigger());

        /* Sort by priority */
        references.sort((c1, c2) -> {
            if (c1.getPriority() < c2.getPriority()) return 1;
            else if (c1.getPriority() > c2.getPriority()) return -1;
            else return 0;
        });

        setCommands(references);
    }

    public static BlockCommandManager getInstance() {
        if (instance == null) instance = new BlockCommandManager();
        return instance;
    }
}
