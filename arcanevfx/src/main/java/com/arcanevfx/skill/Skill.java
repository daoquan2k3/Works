package com.arcanevfx.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Base contract for all server-authoritative combat skills that trigger client VFX.
 */
public interface Skill {

    ResourceLocation getId();

    default Component getDisplayName() {
        return Component.translatable("skill." + getId().getNamespace() + "." + getId().getPath());
    }

    int getCooldownTicks();

    void execute(ServerLevel level, ServerPlayer caster);
}
