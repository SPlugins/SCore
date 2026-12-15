package com.ssomar.score.usedapi;

import com.ssomar.score.features.custom.headfeatures.HeadBuilder118;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Optional;

/**
 * Reference Repository: https://github.com/SilentDevelopment/HeadDB
 * <br/><br/>
 * Hook for HeadDB 7+ (io.github.silentdevelopment.headdb).
 * The HeadDB API is built from Java records, which SCore (release 8) cannot compile against,
 * so the API is called through reflection. HeadDB 7 itself requires Java 25, so it is always available at runtime.
 */
public class HeadDB {

    private static final String SERVICE_CLASS = "io.github.silentdevelopment.headdb.HeadDBService";
    private static final String HEAD_ID_CLASS = "io.github.silentdevelopment.headdb.model.HeadId";
    private static final String TEXTURE_BASE_URL = "http://textures.minecraft.net/texture/";

    /* The service is looked up on every call: HeadDB registers a new instance on each /headdb reload */
    private static Optional<String> getTextureUrl(int id) {
        try {
            for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
                if (!serviceClass.getName().equals(SERVICE_CLASS)) continue;

                RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(serviceClass);
                if (registration == null) return Optional.empty();
                Object service = registration.getProvider();

                // HeadId.remote(int) -> "remote:<id>"
                Class<?> headIdClass = Class.forName(HEAD_ID_CLASS, true, serviceClass.getClassLoader());
                Object headId = headIdClass.getMethod("remote", int.class).invoke(null, id);

                // HeadDBService.find(HeadId) -> Optional<Head>
                Optional<?> head = (Optional<?>) serviceClass.getMethod("find", headIdClass).invoke(service, headId);
                if (!head.isPresent()) return Optional.empty();

                // Head.texture().hash()
                Object texture = head.get().getClass().getMethod("texture").invoke(head.get());
                String hash = (String) texture.getClass().getMethod("hash").invoke(texture);
                return Optional.of(TEXTURE_BASE_URL + hash);
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return Optional.empty();
    }

    public static ItemStack getHead(int id) {
        return getTextureUrl(id).map(HeadBuilder118::getHead).orElse(null);
    }

    public static String getBase64(int id) {
        return getTextureUrl(id).map(HeadBuilder118::getBase64FromUrl).orElse("");
    }
}
