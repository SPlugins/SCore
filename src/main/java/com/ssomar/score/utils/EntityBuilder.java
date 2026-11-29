package com.ssomar.score.utils;

import com.ssomar.score.SCore;
import com.ssomar.score.usedapi.Dependency;
import com.ssomar.score.usedapi.MythicMobsAPI;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds the entity of an {@code entity:} argument (SPAWN_ENTITY, SPAWN_ENTITY_ON_CURSOR, CHANGE_TO).
 * <p>
 * Accepted forms : a MythicMobs id, an {@link EntityType} name ({@code ZOMBIE}), or an SNBT definition :
 * {@code iron_golem{NoAI:1b}}, {@code minecraft:iron_golem{NoAI:1b}}, {@code minecraft:iron_golem} or the raw
 * compound {@code {id:"minecraft:iron_golem",NoAI:1b}} (format of {@code EntitySnapshot#getAsString()}).
 * <p>
 * The {@code type{...}} form is rewritten to the raw compound : {@code EntityFactory#createEntitySnapshot} only parses a
 * compound carrying an {@code id}, so {@code iron_golem{NoAI:1b}} used to fail and a pig was spawned silently
 * (Kriptic, 2026-11-20). An entity that cannot be built now spawns nothing and logs a warning (once per definition).
 */
public class EntityBuilder {

    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private final String entityDefinitionToBuild;

    public EntityBuilder(String entityDefinitionToBuild) {
        this.entityDefinitionToBuild = entityDefinitionToBuild;
    }

    /**
     * @return the spawned entity, or null if the definition cannot be built (a warning is logged, nothing spawns)
     */
    public Entity buildEntity(Location location) {
        Entity entity = null;

        String entityName = entityDefinitionToBuild;
        if (entityName == null || location == null || location.getWorld() == null) return null;

        // Try MythicMobs
        if (Dependency.MYTHIC_MOBS.isEnabled()) entity = MythicMobsAPI.buildMythicMob(entityName, location);
        if (entity != null) return entity;

        // Basic entity
        EntityType entityType = basicType(entityName);
        if (entityType != null) return location.getWorld().spawnEntity(location, entityType);

        return spawnFromSnapshot(entityName, location);
    }

    /**
     * @return the type of the entity to build, or null if it cannot be read
     */
    public EntityType getEntityType() {
        if (entityDefinitionToBuild == null) return null;
        EntityType entityType = basicType(entityDefinitionToBuild);
        if (entityType != null) return entityType;
        String snapshotInput = toSnapshotInput(entityDefinitionToBuild);
        if (snapshotInput == null) return null;
        try {
            return Bukkit.getEntityFactory().createEntitySnapshot(snapshotInput).getEntityType();
        } catch (Exception | LinkageError ignored) {
            return null;
        }
    }

    private static EntityType basicType(String entityName) {
        try {
            return EntityType.valueOf(entityName.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Spawns an entity from an SNBT definition (see {@link #toSnapshotInput(String)}).
     * Needs {@code Bukkit.getEntityFactory()} (1.20.5+) : on older servers, or if the definition cannot be parsed,
     * nothing spawns and a warning is logged once per definition.
     *
     * @return the spawned entity or null
     */
    public static Entity spawnFromSnapshot(String definition, Location location) {
        String snapshotInput = toSnapshotInput(definition);
        if (snapshotInput == null) {
            warnOnce(definition, "unknown entity type or unreadable definition");
            return null;
        }
        try {
            return Bukkit.getEntityFactory().createEntitySnapshot(snapshotInput).createEntity(location);
        } catch (LinkageError e) {
            warnOnce(definition, "SNBT entity definitions need Minecraft 1.20.5+ (" + e.getClass().getSimpleName() + ")");
        } catch (Exception e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            warnOnce(definition, "invalid SNBT, parsed as " + snapshotInput + " : " + cause.getMessage());
        }
        return null;
    }

    /**
     * Converts an entity definition to the input of {@code EntityFactory#createEntitySnapshot} (an SNBT compound with
     * an {@code id}).
     * <ul>
     *     <li>{@code {id:"minecraft:zombie",...}} : unchanged</li>
     *     <li>{@code iron_golem{NoAI:1b}} / {@code IRON_GOLEM{NoAI:1b}} : {@code {id:"minecraft:iron_golem",NoAI:1b}}</li>
     *     <li>{@code mypack:custom{}} : {@code {id:"mypack:custom"}}</li>
     *     <li>{@code minecraft:iron_golem} : {@code {id:"minecraft:iron_golem"}}</li>
     *     <li>a bare name without namespace nor NBT ({@code PIGG}) : null (unknown type)</li>
     * </ul>
     */
    public static String toSnapshotInput(String definition) {
        if (definition == null) return null;
        String def = definition.trim();
        if (def.isEmpty()) return null;
        if (def.startsWith("{")) return def;

        String type;
        String body;
        int brace = def.indexOf('{');
        if (brace > 0) {
            if (!def.endsWith("}")) return null;
            type = def.substring(0, brace).trim();
            body = def.substring(brace + 1, def.length() - 1).trim();
        } else {
            // A bare name without namespace is an EntityType name that did not match : unknown
            if (!def.contains(":")) return null;
            type = def;
            body = "";
        }
        type = type.toLowerCase(Locale.ROOT);
        if (!type.matches("[a-z0-9_.\\-/:]+")) return null;
        if (!type.contains(":")) type = "minecraft:" + type;

        return "{id:\"" + type + "\"" + (body.isEmpty() ? "" : "," + body) + "}";
    }

    private static void warnOnce(String definition, String reason) {
        if (!WARNED.add(definition)) return;
        String msg = "Cannot build the entity '" + definition + "' (" + reason + "), nothing is spawned. "
                + "Use an entity type (ZOMBIE), a MythicMobs id or an SNBT definition like iron_golem{NoAI:1b}";
        try {
            SCore.plugin.getLogger().warning(msg);
        } catch (Throwable ignored) {
            System.out.println("[SCore] " + msg);
        }
    }
}
