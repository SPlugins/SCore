package com.ssomar.score.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * SPAWN_ENTITY entity:iron_golem{NoAI:1b} (Kriptic, 2026-11-20) : EntityFactory#createEntitySnapshot only parses a
 * compound with an id, the type{...} form must be rewritten to it.
 */
class EntityBuilderSnbtTest {

    @Test
    void typeWithNbtBecomesCompoundWithId() {
        assertEquals("{id:\"minecraft:iron_golem\",NoAI:1b}", EntityBuilder.toSnapshotInput("iron_golem{NoAI:1b}"));
        assertEquals("{id:\"minecraft:iron_golem\",NoAI:1b}", EntityBuilder.toSnapshotInput("IRON_GOLEM{NoAI:1b}"));
        assertEquals("{id:\"minecraft:iron_golem\",NoAI:1b}", EntityBuilder.toSnapshotInput("minecraft:iron_golem{NoAI:1b}"));
        assertEquals("{id:\"minecraft:iron_golem\",CustomName:\"QAGolem\",attributes:[{id:\"minecraft:max_health\",base:60d}]}",
                EntityBuilder.toSnapshotInput("iron_golem{CustomName:\"QAGolem\",attributes:[{id:\"minecraft:max_health\",base:60d}]}"));
    }

    @Test
    void emptyNbtAndNamespacedTypeWithoutNbt() {
        assertEquals("{id:\"minecraft:zombie\"}", EntityBuilder.toSnapshotInput("zombie{}"));
        assertEquals("{id:\"minecraft:zombie\"}", EntityBuilder.toSnapshotInput("minecraft:zombie"));
        assertEquals("{id:\"mypack:thing\"}", EntityBuilder.toSnapshotInput("mypack:thing{}"));
    }

    @Test
    void rawCompoundIsUnchanged() {
        String raw = "{id:\"minecraft:iron_golem\",NoAI:1b}";
        assertEquals(raw, EntityBuilder.toSnapshotInput(raw));
    }

    @Test
    void unreadableDefinitionsGiveNull() {
        assertNull(EntityBuilder.toSnapshotInput(null));
        assertNull(EntityBuilder.toSnapshotInput(""));
        assertNull(EntityBuilder.toSnapshotInput("PIGG"));
        assertNull(EntityBuilder.toSnapshotInput("iron_golem{NoAI:1b"));
        assertNull(EntityBuilder.toSnapshotInput("iron golem{NoAI:1b}"));
    }
}
