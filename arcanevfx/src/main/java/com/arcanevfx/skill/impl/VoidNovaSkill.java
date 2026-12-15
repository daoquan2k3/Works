package com.arcanevfx.skill.impl;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.network.ModNetwork;
import com.arcanevfx.skill.Skill;
import com.arcanevfx.skill.SkillDamageUtils;
import com.arcanevfx.vfx.VfxPresetIds;
import com.arcanevfx.vfx.VfxSpawnContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Demo AoE nova skill combining ground shockwave ring, expanding energy dome, orbital ribbons, and particles.
 */
public final class VoidNovaSkill implements Skill {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, "void_nova");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public int getCooldownTicks() {
        return 80;
    }

    @Override
    public void execute(ServerLevel level, ServerPlayer caster) {
        Vec3 center = caster.position().add(0.0, 0.1, 0.0);
        Vec3 target = center.add(caster.getLookAngle().normalize().scale(4.0));

        SkillDamageUtils.damageSphere(level, caster, center.add(0.0, 0.9, 0.0), 6.0, 12.0f, 1.25);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 0.65f);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 0.85f, 0.8f);

        ModNetwork.spawnVfxNear(level, new VfxSpawnContext(VfxPresetIds.VOID_NOVA, center, target, 1.0f), 80.0);
    }
}
