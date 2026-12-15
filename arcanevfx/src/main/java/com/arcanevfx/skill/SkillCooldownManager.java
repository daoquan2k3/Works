package com.arcanevfx.skill;

import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks per-player skill cooldowns in game ticks.
 */
public final class SkillCooldownManager {

    private final Map<UUID, Map<ResourceLocation, Long>> readyAtTick = new HashMap<>();

    public boolean isReady(UUID playerId, ResourceLocation skillId, long currentTick) {
        return getRemainingTicks(playerId, skillId, currentTick) <= 0;
    }

    public long getRemainingTicks(UUID playerId, ResourceLocation skillId, long currentTick) {
        Map<ResourceLocation, Long> map = readyAtTick.get(playerId);
        if (map == null) {
            return 0;
        }
        Long readyTick = map.get(skillId);
        if (readyTick == null) {
            return 0;
        }
        return Math.max(0L, readyTick - currentTick);
    }

    public void setCooldown(UUID playerId, ResourceLocation skillId, long currentTick, int cooldownTicks) {
        if (cooldownTicks <= 0) {
            return;
        }
        readyAtTick
                .computeIfAbsent(playerId, ignored -> new HashMap<>())
                .put(skillId, currentTick + cooldownTicks);
    }

    public void clearPlayer(UUID playerId) {
        readyAtTick.remove(playerId);
    }

    public void clearAll() {
        readyAtTick.clear();
    }
}
