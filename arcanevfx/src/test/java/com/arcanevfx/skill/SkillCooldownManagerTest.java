package com.arcanevfx.skill;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SkillCooldownManagerTest {

    @Test
    void cooldownTracksRemainingTicksAndExpiration() {
        SkillCooldownManager manager = new SkillCooldownManager();
        UUID player = UUID.randomUUID();
        ResourceLocation skill = ResourceLocation.fromNamespaceAndPath("arcanevfx", "crimson_slash");

        assertTrue(manager.isReady(player, skill, 100L));
        assertEquals(0L, manager.getRemainingTicks(player, skill, 100L));

        manager.setCooldown(player, skill, 100L, 40);
        assertFalse(manager.isReady(player, skill, 100L));
        assertEquals(40L, manager.getRemainingTicks(player, skill, 100L));
        assertEquals(15L, manager.getRemainingTicks(player, skill, 125L));

        assertTrue(manager.isReady(player, skill, 140L));
        assertEquals(0L, manager.getRemainingTicks(player, skill, 150L));
    }

    @Test
    void clearPlayerRemovesTrackedCooldowns() {
        SkillCooldownManager manager = new SkillCooldownManager();
        UUID player = UUID.randomUUID();
        ResourceLocation skill = ResourceLocation.fromNamespaceAndPath("arcanevfx", "void_nova");

        manager.setCooldown(player, skill, 50L, 80);
        assertFalse(manager.isReady(player, skill, 60L));

        manager.clearPlayer(player);
        assertTrue(manager.isReady(player, skill, 60L));
    }
}
