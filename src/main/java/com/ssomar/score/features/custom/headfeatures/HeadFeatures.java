package com.ssomar.score.features.custom.headfeatures;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.ssomar.score.SCore;
import com.ssomar.score.features.*;
import com.ssomar.score.features.editor.GenericFeatureParentEditor;
import com.ssomar.score.features.editor.GenericFeatureParentEditorManager;
import com.ssomar.score.features.types.UncoloredStringFeature;
import com.ssomar.score.menu.GUI;
import com.ssomar.score.splugin.SPlugin;
import com.ssomar.score.usedapi.HeadDB;
import com.ssomar.score.usedapi.HeadDatabase;
import com.ssomar.score.utils.FixedMaterial;
import com.ssomar.score.utils.emums.ResetSetting;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@Setter
public class HeadFeatures extends FeatureWithHisOwnEditor<HeadFeatures, HeadFeatures, GenericFeatureParentEditor, GenericFeatureParentEditorManager> implements FeatureForItem {

    private UncoloredStringFeature headValue;
    private UncoloredStringFeature headDBID;

    /**
     * Creates the head feature group (headValue + headDBID) under the given parent.
     */
    public HeadFeatures(FeatureParentInterface parent) {
        super(parent, FeatureSettingsSCore.headFeatures);
        reset();
    }

    @Override
    public void reset() {
        this.headValue = new UncoloredStringFeature(this, Optional.empty(), FeatureSettingsSCore.headValue, false);
        this.headDBID = new UncoloredStringFeature(this, Optional.empty(), FeatureSettingsSCore.headDBID, false);
    }

    @Override
    public List<String> load(SPlugin plugin, ConfigurationSection config, boolean isPremiumLoading) {
        List<String> errors = new ArrayList<>();
        errors.addAll(headValue.load(plugin, config, isPremiumLoading));
        errors.addAll(headDBID.load(plugin, config, isPremiumLoading));

        return errors;
    }

    /**
     * Builds the raw head item from headDBID (HeadDatabase/HeadDB) or headValue (base64 texture),
     * falling back to a plain item of {@code or}. Use {@link #getHeadOr(Material)} instead.
     */
    private ItemStack getHeadOrSub(Material or) {
        if (headDBID.getValue().isPresent()) {
            if (SCore.hasHeadDatabase) {
                ItemStack item = HeadDatabase.getInstance().getHead(headDBID.getValue().get());
                if (item != null) return item;
                else {
                    SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                    SCore.plugin.getLogger().severe(" If you use HeadDB, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                }
            }
            if (SCore.hasHeadDB) {
                try {
                    ItemStack item = HeadDB.getHead(Integer.valueOf(headDBID.getValue().get()));
                    if (item != null) return item;
                    else {
                        SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                        SCore.plugin.getLogger().severe(" If you use HeadDD, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                    }
                } catch (Exception ignored) {
                    SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                    SCore.plugin.getLogger().severe(" If you use HeadDB, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                }
            }
        } else if (headValue.getValue().isPresent() && SCore.is1v13Plus()) {
            return createHeadFromValue_1v13_to_latest(headValue.getValue().get());
        } else if (headValue.getValue().isPresent() && SCore.is1v12Less()) {
            return createHeadFromValue_1v8_to_1v12(headValue.getValue().get());
        }

        return new ItemStack(or);
    }

    /**
     * Builds a player head skinned with the given base64 texture value
     * (HeadBuilder118 on 1.18+, reflection on the "profile" field below that).
     */
    private ItemStack createHeadFromValue_1v13_to_latest(String value) {
        ItemStack newHead = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta itemMeta = (SkullMeta) newHead.getItemMeta();

        if (SCore.is1v18Plus()) {
            try {
                newHead = HeadBuilder118.getHead(HeadBuilder118.getUrlFromBase64(value).toString());
            } catch (Exception e) {
                SCore.plugin.getLogger().severe("Error when creating the Head with headValue: " + value + " - " + e.getMessage());
            }
        } else if (SCore.is1v13Plus()) {
            GameProfile profile = getGameProfile(value);
            Field profileField = null;
            try {
                profileField = itemMeta.getClass().getDeclaredField("profile");
            } catch (NoSuchFieldException e1) {
                e1.printStackTrace();
            } catch (SecurityException e1) {
                e1.printStackTrace();
            }
            profileField.setAccessible(true);
            try {
                profileField.set(itemMeta, profile);
            } catch (IllegalArgumentException e) {
                e.printStackTrace();
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
            newHead.setItemMeta((ItemMeta) itemMeta);
        }
        return newHead;
    }

    private ItemStack createHeadFromValue_1v8_to_1v12(String value) {
        // Copypasted from https://www.spigotmc.org/threads/how-to-create-heads-with-custom-base64-texture.352562/
        ItemStack head = new ItemStack(Material.getMaterial("SKULL_ITEM"), 1, (short)3);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8)), "");
        profile.getProperties().put("textures", new Property("textures", value));
        Field profileField = null;
        try {
            profileField = meta.getClass().getDeclaredField("profile");
            profileField.setAccessible(true);
            profileField.set(meta, profile);
        } catch (IllegalArgumentException | IllegalAccessException | NoSuchFieldException | SecurityException e) {
            e.printStackTrace();
        }
        head.setItemMeta(meta);
        return head;
    }

    /**
     * Returns the configured custom head item, or a plain item of {@code or} if no head is set.
     * Custom-texture heads are passed through an inventory so they serialize correctly.
     */
    public ItemStack getHeadOr(Material or) {
        ItemStack item = getHeadOrSub(or);

        if(item.getType() == or || headDBID.getValue().isPresent()) return item;

        /*DONT DELETE THIS
         *  the method help to serialize the item if the material is player_head
         *  if you delete this method, player_head with custom headValue won't be give for isDisabledStack true
         */
        Inventory inv = Bukkit.createInventory(null, 18);
        inv.addItem(item);
        for (ItemStack it : inv.getContents()) {
            if (it == null) continue;
            else {
                return it;
            }
        }
        return item;
    }

    /**
     * Creates a dummy GameProfile carrying the given base64 texture, used to skin heads on pre-1.18 servers.
     */
    public GameProfile getGameProfile(String input) {
        GameProfile profile = new GameProfile(UUID.fromString("b33183ad-e9c0-4d48-8eea-f8c9358d3568"), "test");
        profile.getProperties().put("textures", new Property("textures", input));
        return profile;
    }

    @Override
    public void save(ConfigurationSection config) {
        headValue.save(config);
        headDBID.save(config);
    }

    @Override
    public HeadFeatures getValue() {
        return this;
    }

    @Override
    public HeadFeatures initItemParentEditor(GUI gui, int slot) {
        String[] finalDescription = new String[getEditorDescription().length + 3];
        System.arraycopy(getEditorDescription(), 0, finalDescription, 0, getEditorDescription().length);
        finalDescription[finalDescription.length - 3] = GUI.CLICK_HERE_TO_CHANGE;
        if (headValue.getValue().isPresent())
            finalDescription[finalDescription.length - 2] = "&7Head value: &a&l✔";
        else
            finalDescription[finalDescription.length - 2] = "&7Head value: &c&l✘";

        if (headDBID.getValue().isPresent())
            finalDescription[finalDescription.length - 1] = "&7Head DB ID: &a&l✔";
        else
            finalDescription[finalDescription.length - 1] = "&7Head DB ID: &c&l✘";

        gui.createItem(getHeadOr(FixedMaterial.getHead()), 1, slot, GUI.TITLE_COLOR + getEditorName(), false, false, finalDescription);
        return this;
    }

    @Override
    public void updateItemParentEditor(GUI gui) {

    }

    @Override
    public HeadFeatures clone(FeatureParentInterface newParent) {
        HeadFeatures dropFeatures = new HeadFeatures(newParent);
        dropFeatures.setHeadValue(headValue.clone(dropFeatures));
        dropFeatures.setHeadDBID(headDBID.clone(dropFeatures));
        return dropFeatures;
    }

    @Override
    public List<FeatureInterface> getFeatures() {
        List<FeatureInterface> features = new ArrayList<>();
        features.add(headValue);
        features.add(headDBID);
        return features;
    }

    @Override
    public String getParentInfo() {
        return getParent().getParentInfo();
    }

    @Override
    public ConfigurationSection getConfigurationSection() {
        return getParent().getConfigurationSection();
    }

    @Override
    public File getFile() {
        return getParent().getFile();
    }

    @Override
    public void reload() {
        for (FeatureInterface feature : (List<FeatureInterface>) getParent().getFeatures()) {
            if (feature instanceof HeadFeatures) {
                HeadFeatures hiders = (HeadFeatures) feature;
                hiders.setHeadValue(headValue);
                hiders.setHeadDBID(headDBID);
                break;
            }
        }
    }

    @Override
    public void openBackEditor(@NotNull Player player) {
        getParent().openEditor(player);
    }

    @Override
    public void openEditor(@NotNull Player player) {
        GenericFeatureParentEditorManager.getInstance().startEditing(player, this);
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public boolean isApplicable(@NotNull FeatureForItemArgs args) {
        return args.getMeta() instanceof SkullMeta;
    }

    @Override
    public void applyOnItemMeta(@NotNull FeatureForItemArgs args) {

        if (!isAvailable() || !isApplicable(args)) return;

        ItemMeta meta = args.getMeta();
        SkullMeta skullMeta = (SkullMeta) meta;

        boolean headAlreadySet = false;

        if (headDBID.getValue().isPresent()) {
            if (SCore.hasHeadDatabase) {
                ItemStack item = HeadDatabase.getInstance().getHead(headDBID.getValue().get());
                if (item != null) {
                    SkullMeta headMeta = (SkullMeta) item.getItemMeta();
                    if(SCore.is1v19Plus()) {
                        if (headMeta != null && headMeta.getOwnerProfile() != null) {
                            skullMeta.setOwnerProfile(headMeta.getOwnerProfile());
                            headAlreadySet = true;
                        }
                    }
                    else headValue.setValue(Optional.of(HeadDatabase.getInstance().getBase64(headDBID.getValue().get())));
                } else {
                    SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                    SCore.plugin.getLogger().severe(" If you use HeadDB, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                }
            }
            if (SCore.hasHeadDB) {
                try {
                    ItemStack item = HeadDB.getHead(Integer.valueOf(headDBID.getValue().get()));
                    if (item != null) {
                        SkullMeta headMeta = (SkullMeta) item.getItemMeta();
                        if(SCore.is1v19Plus()) {
                            if (headMeta != null && headMeta.getOwnerProfile() != null) {
                                skullMeta.setOwnerProfile(headMeta.getOwnerProfile());
                                headAlreadySet = true;
                            }
                        }
                        else headValue.setValue(Optional.of(HeadDB.getBase64(Integer.valueOf(headDBID.getValue().get()))));
                    } else {
                        SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                        SCore.plugin.getLogger().severe(" If you use HeadDD, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                    }
                } catch (Exception ignored) {
                    SCore.plugin.getLogger().severe(" Error when creating the Head: " + headDBID.getValue().get() + " invalid head database id ! (" + headDBID.getValue().get() + ")");
                    SCore.plugin.getLogger().severe(" If you use HeadDB, be sure that the plugin has finish to fetch all the custom head (generally it takes 20-30 seconds after the start of the server) !");
                }
            }
        }
        if (!headAlreadySet && headValue.getValue().isPresent() && SCore.is1v13Plus()) {

            if (SCore.is1v18Plus()) {
                try {
                    HeadBuilder118.modifyMeta(skullMeta, HeadBuilder118.getUrlFromBase64(headValue.getValue().get()).toString());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                GameProfile profile = getGameProfile(this.headValue.getValue().get());
                Field profileField = null;
                try {
                    profileField = meta.getClass().getDeclaredField("profile");
                } catch (NoSuchFieldException e1) {
                    e1.printStackTrace();
                } catch (SecurityException e1) {
                    e1.printStackTrace();
                }
                profileField.setAccessible(true);
                try {
                    profileField.set(meta, profile);
                } catch (IllegalArgumentException e) {
                    e.printStackTrace();
                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                }

            }
        } else if (!headAlreadySet && headValue.getValue().isPresent()) {
            // 1.12 or lower
            // Copypasted from https://www.spigotmc.org/threads/how-to-create-heads-with-custom-base64-texture.352562/
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(headValue.getValue().get().getBytes(StandardCharsets.UTF_8)), "");
            profile.getProperties().put("textures", new Property("textures", headValue.getValue().get()));
            Field profileField = null;
            try {
                profileField = skullMeta.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                profileField.set(skullMeta, profile);
            } catch (IllegalArgumentException | IllegalAccessException | NoSuchFieldException | SecurityException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void loadFromItemMeta(@NotNull FeatureForItemArgs args) {

        SkullMeta meta = (SkullMeta) args.getMeta();
        if (SCore.is1v18Plus()) {
            if (meta.getOwnerProfile() != null) {
                //SsomarDev.testMsg("HeadFeatures loadFromItemMeta: the owner profile " + meta.getOwnerProfile(), true);
                String url = meta.getOwnerProfile().getTextures().getSkin().toString();
                //SsomarDev.testMsg("HeadFeatures loadFromItemMeta: the url " + url, true);
                headValue.setValue(Optional.of(HeadBuilder118.getBase64FromUrl(url)));
            }
        } else {
            // 1.17 or lower: read the texture straight from the meta's GameProfile
            //GameProfile profile = getGameProfile(headValue);
            Field profileField = null;
            try {
                profileField = meta.getClass().getDeclaredField("profile");
            } catch (NoSuchFieldException e1) {
                e1.printStackTrace();
            } catch (SecurityException e1) {
                e1.printStackTrace();
            }
            profileField.setAccessible(true);
            try {
                GameProfile profile = (GameProfile) profileField.get(meta);
                if (profile == null) return;
                for (Property p : profile.getProperties().get("textures")) {
                    getHeadValue().setValue(Optional.of(p.getValue()));
                    break;
                }
            } catch (IllegalArgumentException | IllegalAccessException | NoSuchMethodError ignored) {}
        }
    }

    @Override
    public ResetSetting getResetSetting() {
        return ResetSetting.HEAD;
    }
}
