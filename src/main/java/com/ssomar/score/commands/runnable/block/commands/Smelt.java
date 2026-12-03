package com.ssomar.score.commands.runnable.block.commands;

import com.ssomar.score.SCore;
import com.ssomar.score.commands.runnable.ActionInfo;
import com.ssomar.score.commands.runnable.SCommandToExec;
import com.ssomar.score.commands.runnable.block.BlockCommand;
import com.ssomar.score.events.BlockBreakEventExtension;
import com.ssomar.score.usedapi.AuraSkillsSmeltTracker;
import com.ssomar.score.utils.FixedMaterial;
import com.ssomar.score.utils.safebreak.SafeBreak;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/* SMELT */
public class Smelt extends BlockCommand {

    /*
     * Materials whose name changed between versions, resolved once instead of on every smelted block
     * (on 1.12, FixedMaterial throws and catches an exception for each name that doesn't exist).
     * No version check here: SCore may not have detected the server version yet when this class loads.
     */
    /** NETHER_BRICK_ITEM on 1.12 and lower (NETHER_BRICK is the block there), NETHER_BRICK on 1.13+ */
    private static final Material NETHER_BRICK_ITEM_MAT = FixedMaterial.getMaterial(Arrays.asList("NETHER_BRICK_ITEM", "NETHER_BRICK"));
    private static final Material TERRACOTTA_MAT = FixedMaterial.getMaterial(Arrays.asList("TERRACOTTA", "HARD_CLAY"));
    private static final Material SNOWBALL_MAT = FixedMaterial.getMaterial(Arrays.asList("SNOWBALL", "SNOW_BALL"));
    /** Only used on 1.12 and lower */
    private static final Material INK_SACK_MAT = FixedMaterial.getMaterial(Arrays.asList("INK_SAC", "INK_SACK"));
    /** Only used on 1.13 */
    private static final Material CACTUS_GREEN_MAT = FixedMaterial.getMaterial(Arrays.asList("CACTUS_GREEN"));

    @Override
    public void run(Player p, @NotNull Block block, SCommandToExec sCommandToExec) {
        List<String> args = sCommandToExec.getOtherArgs();
        ActionInfo aInfo = sCommandToExec.getActionInfo();

        UUID pUUID = null;
        if (p != null) pUUID = p.getUniqueId();

        boolean event = true;
        if (args.size() >= 1) {
            event = Boolean.parseBoolean(args.get(0));
        }
        // if its from an event generated
        if(event && aInfo.isEventFromCustomBreakCommand() && aInfo.getBreakCause() == BlockBreakEventExtension.BreakCause.SMELT) return;

        if (SafeBreak.verifSafeBreak(pUUID, block)) {
            /* No player (EB loop, EE...): no tool, so no fortune */
            ItemStack itemInHand = getItemInMainHand(p);

            ItemStack smelted = getSmeltedItem(block.getType());
            if (smelted == null) return;

            /* Record before the break, AuraSkills rolls its luck extra drops during the BlockBreakEvent */
            AuraSkillsSmeltTracker.recordSmelt(pUUID, block);

            // Determine the amount of smelted item to drop
            int amountToDrop = 1;
            Enchantment fortune = SCore.is1v20v5Plus() ? Enchantment.FORTUNE : Enchantment.getByName("LOOT_BONUS_BLOCKS");
            if (itemInHand != null && itemInHand.containsEnchantment(fortune)) {
                int fortuneLevel = itemInHand.getEnchantmentLevel(fortune);
                amountToDrop = ThreadLocalRandom.current().nextInt(fortuneLevel + 1) + 1;
            }
            // BREAK (a cancelled break keeps the block: no smelted item then)
            if (!SafeBreak.breakBlockWithEvent(block, pUUID, aInfo.getSlot(), false, event, false, BlockBreakEventExtension.BreakCause.SMELT)) return;

            // Drop the smelted item
            Location dropLocation = block.getLocation();
            // Clone the smelted item (not just its type) to keep its data value, e.g. cactus green on 1.12
            ItemStack toDrop = smelted.clone();
            toDrop.setAmount(amountToDrop);
            block.getWorld().dropItemNaturally(dropLocation, toDrop);
        }
    }

    public static void dropItemWithFortune(Block b, Player p, Material blockMat) {
        dropItemWithFortune(b, p, new ItemStack(blockMat));
    }

    /**
     * Drops the smelted item, keeping its data value (e.g. cactus green is INK_SACK:2 on 1.12).
     */
    public static void dropItemWithFortune(Block b, Player p, ItemStack smelted) {
        Material blockMat = smelted.getType();
        int amountToDrop = 1;
        // Smelt fortune will only work for ores
        ArrayList<Material> whitelist = new ArrayList<>(Arrays.asList(Material.IRON_INGOT, Material.GOLD_INGOT, Material.getMaterial("COPPER_INGOT")));

        if (whitelist.contains(blockMat)) {
            Enchantment fortune = SCore.is1v20v5Plus() ? Enchantment.FORTUNE : Enchantment.getByName("LOOT_BONUS_BLOCKS");

            ItemStack itemInHand = getItemInMainHand(p);
            if (itemInHand != null && itemInHand.getType() != Material.AIR && itemInHand.containsEnchantment(fortune)) {
                int fortuneLevel = itemInHand.getEnchantmentLevel(fortune);
                amountToDrop = ThreadLocalRandom.current().nextInt(fortuneLevel + 1) + 1;
            }
        }
        ItemStack toDrop = smelted.clone();
        toDrop.setAmount(amountToDrop);
        b.getWorld().dropItemNaturally(b.getLocation(), toDrop);
    }

    /**
     * PlayerInventory#getItemInMainHand() doesn't exist in 1.8 (no off hand before 1.9).
     * @param p the player, can be null
     * @return the item in the player's (main) hand, or null if there's no player
     */
    private static ItemStack getItemInMainHand(Player p) {
        if (p == null) return null;
        if (SCore.is1v8()) return p.getInventory().getItemInHand();
        return p.getInventory().getItemInMainHand();
    }

    /**
     * Redstone, Lapis, Diamond and Emerald ores are ignored because
     * when you break those ores, they do not need to be smelt.
     * @param material
     * @return smelt version of a material (returned ItemStack is just a regular material). If there's no
     * smeltable version of the provided Material enum, it will return a null ItemStack.
     */
    public static ItemStack getSmeltedItem(Material material) {

        ItemStack result = null;

        switch (material) {
            case STONE:
                // SMOOTH_STONE is added at 1.13
                if (SCore.is1v12Less()) return result;
                result = new ItemStack(Material.SMOOTH_STONE);
                break;
            case WHITE_TERRACOTTA:
                result = new ItemStack(Material.WHITE_GLAZED_TERRACOTTA);
                break;
            case ORANGE_TERRACOTTA:
                result = new ItemStack(Material.ORANGE_GLAZED_TERRACOTTA);
                break;
            case MAGENTA_TERRACOTTA:
                result = new ItemStack(Material.MAGENTA_GLAZED_TERRACOTTA);
                break;
            case LIGHT_BLUE_TERRACOTTA:
                result = new ItemStack(Material.LIGHT_BLUE_GLAZED_TERRACOTTA);
                break;
            case YELLOW_TERRACOTTA:
                result = new ItemStack(Material.YELLOW_GLAZED_TERRACOTTA);
                break;
            case LIME_TERRACOTTA:
                result = new ItemStack(Material.LIME_GLAZED_TERRACOTTA);
                break;
            case PINK_TERRACOTTA:
                result = new ItemStack(Material.PINK_GLAZED_TERRACOTTA);
                break;
            case GRAY_TERRACOTTA:
                result = new ItemStack(Material.GRAY_GLAZED_TERRACOTTA);
                break;
            case LIGHT_GRAY_TERRACOTTA:
                result = new ItemStack(Material.LIGHT_GRAY_GLAZED_TERRACOTTA);
                break;
            case CYAN_TERRACOTTA:
                result = new ItemStack(Material.CYAN_GLAZED_TERRACOTTA);
                break;
            case PURPLE_TERRACOTTA:
                result = new ItemStack(Material.PURPLE_GLAZED_TERRACOTTA);
                break;
            case BLUE_TERRACOTTA:
                result = new ItemStack(Material.BLUE_GLAZED_TERRACOTTA);
                break;
            case BROWN_TERRACOTTA:
                result = new ItemStack(Material.BROWN_GLAZED_TERRACOTTA);
                break;
            case GREEN_TERRACOTTA:
                result = new ItemStack(Material.GREEN_GLAZED_TERRACOTTA);
                break;
            case RED_TERRACOTTA:
                result = new ItemStack(Material.RED_GLAZED_TERRACOTTA);
                break;
            case BLACK_TERRACOTTA:
                result = new ItemStack(Material.BLACK_GLAZED_TERRACOTTA);
                break;
            case ACACIA_LOG:
            case BIRCH_LOG:
            case DARK_OAK_LOG:
            case JUNGLE_LOG:
            case OAK_LOG:
            case SPRUCE_LOG:
            case MANGROVE_LOG:
            case CHERRY_LOG:
            case PALE_OAK_LOG:
            case STRIPPED_ACACIA_LOG:
            case STRIPPED_BIRCH_LOG:
            case STRIPPED_DARK_OAK_LOG:
            case STRIPPED_JUNGLE_LOG:
            case STRIPPED_OAK_LOG:
            case STRIPPED_SPRUCE_LOG:
            case STRIPPED_MANGROVE_LOG:
            case STRIPPED_CHERRY_LOG:
            case STRIPPED_PALE_OAK_LOG:
            case ACACIA_WOOD:
            case BIRCH_WOOD:
            case DARK_OAK_WOOD:
            case JUNGLE_WOOD:
            case OAK_WOOD:
            case SPRUCE_WOOD:
            case MANGROVE_WOOD:
            case CHERRY_WOOD:
            case PALE_OAK_WOOD:
            case STRIPPED_ACACIA_WOOD:
            case STRIPPED_BIRCH_WOOD:
            case STRIPPED_DARK_OAK_WOOD:
            case STRIPPED_JUNGLE_WOOD:
            case STRIPPED_OAK_WOOD:
            case STRIPPED_SPRUCE_WOOD:
            case STRIPPED_MANGROVE_WOOD:
            case STRIPPED_CHERRY_WOOD:
            case STRIPPED_PALE_OAK_WOOD:
                result = new ItemStack(Material.CHARCOAL);
                break;
            case COAL_ORE:
            case DEEPSLATE_COAL_ORE:
                result = new ItemStack(Material.COAL);
                break;
            case NETHERRACK:
                result = new ItemStack(NETHER_BRICK_ITEM_MAT);
                break;
            case SAND:
            case RED_SAND:
                result = new ItemStack(Material.GLASS);
                break;
            case COBBLESTONE:
                result = new ItemStack(Material.STONE);
                break;
            case CLAY:
                result = new ItemStack(TERRACOTTA_MAT);
                break;
            case GOLD_ORE:
            case RAW_GOLD:
            case DEEPSLATE_GOLD_ORE:
                result = new ItemStack(Material.GOLD_INGOT);
                break;
            case IRON_ORE:
            case RAW_IRON:
            case DEEPSLATE_IRON_ORE:
                result = new ItemStack(Material.IRON_INGOT);
                break;
            case CACTUS:
                result = getGreenDyeItemStack();
                break;
            case BAMBOO:
                result = new ItemStack(Material.BAMBOO);
                break;
            case SEA_PICKLE:
                result = new ItemStack(Material.LIME_DYE);
                break;
            case KELP:
                result = new ItemStack(Material.DRIED_KELP);
                break;
            case OBSIDIAN:
                // Crying Obsidian is added in 1.16
                if (!SCore.is1v16Plus()) return result;
                result = new ItemStack(Material.CRYING_OBSIDIAN);
                break;
            case GRAVEL:
                result = new ItemStack(Material.FLINT);
                break;
            case SNOW_BLOCK:
                result = new ItemStack(SNOWBALL_MAT);
                break;
            case WARPED_STEM:
            case STRIPPED_WARPED_STEM:
            case WARPED_HYPHAE:
            case STRIPPED_WARPED_HYPHAE:
                result = new ItemStack(Material.WARPED_WART_BLOCK);
                break;
            case COPPER_ORE:
            case RAW_COPPER:
            case DEEPSLATE_COPPER_ORE:
                result = new ItemStack(Material.COPPER_INGOT);
                break;
            case POTATOES:
                result = new ItemStack(Material.BAKED_POTATO);
                break;
            default:
                break;
        }
        return result;
    }

    @Override
    public Optional<String> verify(List<String> args, boolean isFinalVerification) {
        return Optional.empty();
    }

    @Override
    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        names.add("SMELT");
        return names;
    }

    @Override
    public String getTemplate() {
        return "SMELT [generateEvent true or false]";
    }

    @Override
    public ChatColor getColor() {
        return null;
    }

    @Override
    public ChatColor getExtraColor() {
        return null;
    }

    /**
     * Creates a green dye ItemStack with consideration to the server's game version.
     * This method was made due to green dye's multiple changes in the API.
     * @return Green Dye ItemStack that's appropriate for the loaded game version
     */
    private static ItemStack getGreenDyeItemStack() {
        if (SCore.is1v12Less()) {
            return new ItemStack(INK_SACK_MAT, 1, (short) 2);
        } else if (SCore.is1v13()) {
            return new ItemStack(CACTUS_GREEN_MAT);
        } else {
            return new ItemStack(Material.GREEN_DYE);
        }
    }

}
