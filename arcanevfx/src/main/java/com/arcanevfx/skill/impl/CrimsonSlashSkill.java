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
 * Demo melee-arc skill combining 3D slash arcs, ribbon trail, cone sparks, and camera shake.
 */
public final class CrimsonSlashSkill implements Skill {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, "crimson_slash");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public int getCooldownTicks() {
        return 25;
    }

    @Override
    public void execute(ServerLevel level, ServerPlayer caster) {
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 origin = caster.getEyePosition().add(look.scale(0.6)).subtract(0.0, 0.25, 0.0);
        Vec3 target = origin.add(look.scale(4.0));

        SkillDamageUtils.damageCone(level, caster, origin, look, 4.5, 0.25, 8.0f, 0.75);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.85f);

        ModNetwork.spawnVfxNear(level, new VfxSpawnContext(VfxPresetIds.CRIMSON_SLASH, origin, target, 1.0f), 64.0);
    }
}
