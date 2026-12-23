package com.ssomar.score.features.custom.nbttags;

import com.ssomar.score.splugin.SPlugins;
import com.ssomar.executableitems.ExecutableItems;
import com.ssomar.score.SCore;
import com.ssomar.score.SsomarDev;
import com.ssomar.score.editor.NewGUIManager;
import com.ssomar.score.editor.Suggestion;
import com.ssomar.score.features.FeatureAbstract;
import com.ssomar.score.features.FeatureParentInterface;
import com.ssomar.score.features.FeatureRequireSubTextEditorInEditor;
import com.ssomar.score.features.FeatureSettingsSCore;
import com.ssomar.score.languages.messages.TM;
import com.ssomar.score.languages.messages.Text;
import com.ssomar.score.menu.EditorCreator;
import com.ssomar.score.menu.GUI;
import com.ssomar.score.splugin.SPlugin;
import com.ssomar.score.utils.logging.Utils;
import com.ssomar.score.utils.placeholders.StringPlaceholder;
import com.ssomar.score.utils.strings.StringConverter;
import de.tr7zw.nbtapi.NBTItem;
import de.tr7zw.nbtapi.NBTType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class NBTTags extends FeatureAbstract<Optional<List<String>>, NBTTags> implements FeatureRequireSubTextEditorInEditor {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    private ArrayList<NBTTag> tags = new ArrayList<>();

    public NBTTags(FeatureParentInterface parent) {
        super(parent, FeatureSettingsSCore.nbt);
    }

    public static List<String> blackListedTags() {
        List<String> blackListedTags = new ArrayList<>();
        blackListedTags.add("Enchantments");
        blackListedTags.add("Unbreakable");
        blackListedTags.add("Damage");
        blackListedTags.add("display");
        blackListedTags.add("Lore");
        blackListedTags.add("HideFlags");
        blackListedTags.add("score:usage");
        blackListedTags.add("executableitems:ei-id");
        if (!SCore.is1v12Less()) {
            blackListedTags.add("AttributeModifiers");
            blackListedTags.add("CustomModelData");
            // Name is needed in 1.12 for attributeName
            blackListedTags.add("Name");
        }
        return blackListedTags;
    }

    /**
     * This method is used for importing custom nbt values from the held reference ItemStack when running <code>/ei create</code>
     * @param item
     */
    public void load(ItemStack item) {
        if (SCore.hasNBTAPI) {
            NBTItem nbti = new NBTItem(item);
            SsomarDev.testMsg(" >>>>>>> load nbt tags of item: " + item.getType(), true);
            for (String s : nbti.getKeys()) {
                if (blackListedTags().contains(s)) {
                    SsomarDev.testMsg(" >>>>>>> blacklisted tag: " + s, true);
                    continue;
                }
                NBTType type = nbti.getType(s);
                SsomarDev.testMsg(" >>>>>>> load tag: " + s+" type: "+type, true);
                switch (type) {
                    case NBTTagInt:
                        tags.add(new IntNBTTag(s, Integer.toString(nbti.getInteger(s).intValue())));
                        break;
                    case NBTTagByte:
                        tags.add(new ByteNBTTag(s, nbti.getByte(s).byteValue()));
                        break;
                    case NBTTagCompound:
                        tags.add(new CompoundNBTTag(s, nbti.getCompound(s)));
                        break;
                    case NBTTagDouble:
                        tags.add(new DoubleNBTTag(s, Double.toString(nbti.getDouble(s).doubleValue())));
                        break;
                    case NBTTagList:
                        /* Important for attributes in 1.12 */
                        //SsomarDev.testMsg(" >>>>>>> tag list: "+ nbti.getListType(s), false);
                        switch (nbti.getListType(s)) {
                            case NBTTagString:
                                tags.add(new ListStringNBTTag(s, (List<String>) nbti.getStringList(s)));
                                break;
                            default:
                                tags.add(new ListCompoundNBTTag(s, nbti.getCompoundList(s)));
                                break;
                        }
                        break;
                    case NBTTagString:
                        tags.add(new StringNBTTag(s, nbti.getString(s)));
                        break;
                }
            }
        }
    }

    /**
     * This method is typically executed during plugin load and reloads
     * @param sPlugin
     * @param configurationSection
     * @param isPremiumLoading
     * @return
     */
    @Override
    public List<String> load(SPlugin sPlugin, ConfigurationSection configurationSection, boolean isPremiumLoading) {
        tags.clear();
        ArrayList<String> error = new ArrayList<>();
        if (configurationSection.contains("nbt"))
            if (!isPremiumLoading && isRequirePremium()) {
                error.add(StringConverter.coloredString("&cREQUIRE PREMIUM: to edit NBT you need the premium version"));
            } else {
                ConfigurationSection nbtSection = configurationSection.getConfigurationSection("nbt");
                //SsomarDev.testMsg(" >>>>>>> nbtSection: " + nbtSection, true);
                for (String nbtId : nbtSection.getKeys(false)) {
                    ConfigurationSection tagSection = nbtSection.getConfigurationSection(nbtId);
                    String type = tagSection.getString("type").toUpperCase();
                    String key = tagSection.getString("key");
                    //SsomarDev.testMsg(" >>>>>>> tag type: " + type+" key: "+ key, true);
                    NBTTag tag = null;
                    switch (type) {
                        case "BOOLEAN":
                        case "BOOL":
                            tag = new BooleanNBTTag(tagSection);
                            break;
                        case "STRING":
                        case "STR":
                            tag = new StringNBTTag(tagSection);
                            break;
                        case "DOUBLE":
                            tag = new DoubleNBTTag(tagSection);
                            break;
                        case "INTEGER":
                        case "INT":
                            tag = new IntNBTTag(tagSection);
                            break;
                        case "BYTE":
                            tag = new ByteNBTTag(tagSection);
                            break;
                        case "COMPOUND":
                            tag = new CompoundNBTTag(tagSection);
                            break;
                        case "STRING_LIST":
                            tag = new ListStringNBTTag(tagSection);
                            break;
                        case "COMPOUND_LIST":
                            tag = new ListCompoundNBTTag(tagSection);
                            break;
                        default:
                            error.add("&cInvalid nbt type for the nbt with the id: " + nbtId + ", look the wiki !");
                            continue;
                    }
                    tags.add(tag);
                }
            }
        return error;
    }

    public List<String> load(SPlugin sPlugin, List<String> list, boolean isPremiumLoading){
        File file = new File(sPlugin.getPlugin().getDataFolder(), "nbt.yml");
        try {
            file.createNewFile();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        int i = 0;
        for (String s : list){
            String[] split = s.split("::");
            config.set("nbt."+i+".type", split[0]);
            config.set("nbt."+i+".key", split[1]);
            config.set("nbt."+i+".value", split[2]);
            if (split.length >= 4 && split[3].equalsIgnoreCase("true")) {
                config.set("nbt."+i+".saveInPDC", true);
            }
            i++;
        }
        file.delete();

        return load(sPlugin, config, isPremiumLoading);
    }

    public void save(ConfigurationSection config) {
        config.set("nbt", null);
        int i = 0;
        for (NBTTag tag : tags) {
            //SsomarDev.testMsg(" >>>>>>> tag save: " + tag.toString(), true);
            tag.saveInConfig(config, Integer.valueOf(i));
            i++;
        }
    }

    @Override
    public Optional<List<String>> getValue() {
        List<String> list = new ArrayList<>();
        for (NBTTag tag : tags) {
            if (tag instanceof StringNBTTag || tag instanceof BooleanNBTTag || tag instanceof DoubleNBTTag || tag instanceof IntNBTTag)
                list.add(tag.toString());
        }
        return Optional.of(list);
    }

    @Override
    public NBTTags initItemParentEditor(GUI gui, int i) {
        String[] finalDescription = new String[getEditorDescription().length + 2];
        System.arraycopy(getEditorDescription(), 0, finalDescription, 0, getEditorDescription().length);
        finalDescription[finalDescription.length - 2] = GUI.CLICK_HERE_TO_CHANGE;
        finalDescription[finalDescription.length - 1] = TM.g(Text.EDITOR_CURRENTLY_NAME);

        gui.createItem(getEditorMaterial(), 1, i, GUI.TITLE_COLOR + getEditorName(), false, false, finalDescription);
        return this;
    }

    @Override
    public void updateItemParentEditor(GUI gui) {
        gui.updateConditionList(getEditorName(), getCurrentValues(), "&cEMPTY");
    }

    @Override
    public void reset() {
        List<NBTTag> toRemove = new ArrayList<>();
        for (NBTTag tag : tags) {
            if (tag instanceof StringNBTTag || tag instanceof BooleanNBTTag || tag instanceof DoubleNBTTag || tag instanceof IntNBTTag)
                toRemove.add(tag);
        }
        tags.removeAll(toRemove);
    }

    public ItemStack writeNBTTags(ItemStack item) {
        if (tags.isEmpty()) return item;

        // Separate tags that should go into the Persistent Data Container from
        // those that should remain as raw NBT.  PDC is only available on 1.14+
        // (i.e. !is1v13Less()), so on older versions every tag is treated as
        // raw NBT regardless of the saveInPDC flag.
        List<NBTTag> pdcTags = new ArrayList<>();
        List<NBTTag> rawTags = new ArrayList<>();

        for (NBTTag tag : tags) {
            if (tag.isSaveInPDC() && !SCore.is1v13Less()) {
                if (tag instanceof CompoundNBTTag || tag instanceof ListCompoundNBTTag) {
                    SCore.plugin.getLogger().warning(
                            "[ExecutableItems] NBT tag '" + tag.getKey() +
                            "' has saveInPDC:true but its type (COMPOUND/COMPOUND_LIST) " +
                            "cannot be stored in the Persistent Data Container. " +
                            "The tag will be written as raw NBT instead.");
                    rawTags.add(tag);
                } else {
                    pdcTags.add(tag);
                }
            } else {
                rawTags.add(tag);
            }
        }

        // Write raw NBT tags via NBT-API (existing behaviour).
        // The actual NBT.modify() call lives in NBTTagNBTAPIApplier so that
        // this class never directly references ReadWriteNBT and can be loaded
        // even when the NBT-API plugin is absent.
        if (!rawTags.isEmpty() && SCore.hasNBTAPI) {
            NBTTagNBTAPIApplier.applyTags(item, rawTags);
        }

        // Write PDC tags via Bukkit's PersistentDataContainer
        if (!pdcTags.isEmpty()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                PersistentDataContainer pdc = meta.getPersistentDataContainer();
                for (NBTTag tag : pdcTags) {
                    NamespacedKey nsKey = new NamespacedKey(ExecutableItems.getPluginSt(), tag.getKey());
                    if (tag instanceof StringNBTTag) {
                        pdc.set(nsKey, PersistentDataType.STRING, ((StringNBTTag) tag).getValueString());
                    } else if (tag instanceof IntNBTTag) {
                        pdc.set(nsKey, PersistentDataType.INTEGER, Integer.parseInt(StringPlaceholder.replaceRandomPlaceholders(((IntNBTTag) tag).getValueInt())));
                    } else if (tag instanceof DoubleNBTTag) {
                        pdc.set(nsKey, PersistentDataType.DOUBLE, Double.parseDouble(StringPlaceholder.replaceRandomPlaceholders(((DoubleNBTTag) tag).getValueDouble())));
                    } else if (tag instanceof BooleanNBTTag) {
                        // PDC has no dedicated boolean type; store as BYTE (0/1)
                        pdc.set(nsKey, PersistentDataType.BYTE,
                                ((BooleanNBTTag) tag).isValueBoolean() ? (byte) 1 : (byte) 0);
                    } else if (tag instanceof ByteNBTTag) {
                        pdc.set(nsKey, PersistentDataType.BYTE, ((ByteNBTTag) tag).getValueByte());
                    } else if (tag instanceof ListStringNBTTag) {
                        List<String> list = ((ListStringNBTTag) tag).getValue();
                        pdc.set(nsKey, PersistentDataType.STRING, list.toString());
                    }
                }
                item.setItemMeta(meta);
            }
        }

        return item;
    }

    @Override
    public NBTTags clone(FeatureParentInterface featureParentInterface) {
        NBTTags clone = new NBTTags(featureParentInterface);
        clone.tags = this.tags;
        return clone;
    }

    @Override
    public Optional<String> verifyMessageReceived(String s) {
        String[] split = s.split("::");
        if (split.length < 3)
            return Optional.of("&cInvalid format ! &7TYPE::KEY::VALUE[::saveInPDC]");
        String type = split[0].toUpperCase();
        String [] acceptedTypes = new String[]{"BOOLEAN", "STRING", "DOUBLE", "INTEGER"};
        if (!Arrays.asList(acceptedTypes).contains(type))
            return Optional.of("&cInvalid type ! &7BOOLEAN, STRING, DOUBLE, INTEGER");
        if (split.length >= 4 && !split[3].equalsIgnoreCase("true") && !split[3].equalsIgnoreCase("false"))
            return Optional.of("&cInvalid saveInPDC value ! &7true or false");
        return Optional.empty();
    }

    @Override
    public List<String> getCurrentValues() {
        if (getValue().isPresent())
            return getValue().get();
        return new ArrayList<>();
    }

    @Override
    public List<TextComponent> getMoreInfo() {
        return null;
    }

    @Override
    public List<Suggestion> getSuggestions() {
        Suggestion suggestion = new Suggestion("BOOLEAN::MY_KEY::MY_VALUE", "&6[&7Boolean&6]", "&7&oClick here to add a &eboolean &7nbt");
        Suggestion suggestion1 = new Suggestion("STRING::MY_KEY::MY_VALUE", "&6[&7String&6]", "&7&oClick here to add a &estring &7nbt");
        Suggestion suggestion2 = new Suggestion("DOUBLE::MY_KEY::MY_VALUE", "&6[&7Double&6]", "&7&oClick here to add a &edouble &7nbt");
        Suggestion suggestion3 = new Suggestion("INTEGER::MY_KEY::MY_VALUE", "&6[&7Integer&6]", "&7&oClick here to add a &einteger &7nbt");
        ArrayList<Suggestion> suggestions = new ArrayList<>();
        suggestions.add(suggestion);
        suggestions.add(suggestion1);
        suggestions.add(suggestion2);
        suggestions.add(suggestion3);
        return suggestions;
    }

    @Override
    public String getTips() {
        return "&7&o Type &eTYPE&a::&eKEY&a::&eVALUE&a[::&esaveInPDC&a]";
    }

    @Override
    public void sendBeforeTextEditor(Player playerEditor, NewGUIManager manager) {
        List<String> beforeMenu = new ArrayList<>();
        beforeMenu.add("&7➤ Your custom " + getEditorName() + ":");

        HashMap<String, String> suggestions = new HashMap<>();

        EditorCreator editor = new EditorCreator(beforeMenu, (List<String>) manager.currentWriting.get(playerEditor), getEditorName() + ":", true, true, true, true,
                true, true, false, "", suggestions);
        editor.generateTheMenuAndSendIt(playerEditor);
    }

    @Override
    public void finishEditInSubEditor(Player editor, NewGUIManager manager) {
        reset();
        List<NBTTag> saveOthers = new ArrayList<>(tags);
        List<String> values = StringConverter.decoloredString((List<String>) manager.currentWriting.get(editor));
        load(SPlugins.of(ExecutableItems.plugin), values, isRequirePremium());
        tags.addAll(saveOthers);
        manager.requestWriting.remove(editor);
        manager.activeTextEditor.remove(editor);
        updateItemParentEditor((GUI) manager.getCache().get(editor));
    }

}
