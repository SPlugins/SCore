package com.ssomar.score.features.custom.headfeatures;

import com.ssomar.score.SCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.json.JSONObject;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Base64;
import java.util.UUID;

public class HeadBuilder118 {

    private static final UUID RANDOM_UUID = UUID.fromString("b33183ad-e9c0-4d48-8eea-f8c9358d3568"); // We reuse the same "random" UUID all the time
    /*
     * From 1.21.9 the head of an item whose profile has this id showed "always the same other head" whatever the headValue
     * (free-support 1576498772282703944, 26.3): the profile carried the right textures, but a client of 1.21.9+ does not
     * use unsigned textures for a profile with a real id. /give player_head[profile={properties:[...]}] has no id (the nil
     * UUID once read) and shows the right head: the same profile is built here from 1.21.9. Before 1.21.9 the id is kept,
     * so the heads already given keep stacking with the new ones.
     */
    private static final UUID NIL_UUID = new UUID(0L, 0L);

    private static PlayerProfile getProfile(String url) {
        UUID id = SCore.is1v21v9() || SCore.is1v21v10() || SCore.is1v21v11Plus() ? NIL_UUID : RANDOM_UUID;
        PlayerProfile profile = Bukkit.createPlayerProfile(id); // Get a new player profile
        PlayerTextures textures = profile.getTextures();
        URL urlObject;
        try {
            urlObject = new URL(url); // The URL to the skin, for example: https://textures.minecraft.net/texture/18813764b2abc94ec3c3bc67b9147c21be850cdf996679703157f4555997ea63a
        } catch (MalformedURLException exception) {
            throw new RuntimeException("Invalid URL", exception);
        }
        textures.setSkin(urlObject); // Set the skin of the player profile to the URL
        profile.setTextures(textures); // Set the textures back to the profile
        return profile;
    }

    public static ItemStack getHead(String url) {
        PlayerProfile profile = getProfile(url);
        //System.out.println(profile.getTextures().getSkin().toString());
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwnerProfile(profile); // Set the owning player of the head to the player profile
        head.setItemMeta(meta);
        return head;
    }

    public static void modifyMeta(SkullMeta meta, String url) {
        PlayerProfile profile = getProfile(url);
        meta.setOwnerProfile(profile); // Set the owning player of the head to the player profile
    }

    public static URL getUrlFromBase64(String base64) throws MalformedURLException {
        String decoded = new String(Base64.getDecoder().decode(base64));
        JSONObject obj = new JSONObject(decoded);
        String url = obj.getJSONObject("textures").getJSONObject("SKIN").getString("url");
        return new URL(url);
    }

    public static String getBase64FromUrl(String url) {
        PlayerProfile profile = getProfile(url);
        //Create a JSON object with the skin URL
        JSONObject textures = new JSONObject();
        JSONObject skin = new JSONObject();
        skin.put("url", profile.getTextures().getSkin().toString());
        textures.put("SKIN", skin);
        JSONObject profile2 = new JSONObject();
        profile2.put("textures", textures);
        //Encode the JSON object to Base64
        return Base64.getEncoder().encodeToString(profile2.toString().getBytes());
    }

}
