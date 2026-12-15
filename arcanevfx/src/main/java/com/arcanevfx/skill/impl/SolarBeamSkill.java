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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Demo ranged beam skill raycasting to blocks and firing a layered solar beam with impact shockwave.
 */
public final class SolarBeamSkill implements Skill {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, "solar_beam");
    private static final double MAX_RANGE = 28.0;

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public int getCooldownTicks() {
        return 60;
    }

    @Override
    public void execute(ServerLevel level, ServerPlayer caster) {
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 start = caster.getEyePosition().add(look.scale(0.8)).subtract(0.0, 0.15, 0.0);
        Vec3 maxEnd = start.add(look.scale(MAX_RANGE));

        HitResult hit = level.clip(new ClipContext(
                caster.getEyePosition(), maxEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? maxEnd : hit.getLocation();

        SkillDamageUtils.damageSegment(level, caster, start, end, 1.25, 11.0f, 0.9);
        SkillDamageUtils.damageSphere(level, caster, end, 3.0, 5.0f, 0.7);

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.35f);
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 1.2f);

        ModNetwork.spawnVfxNear(level, new VfxSpawnContext(VfxPresetIds.SOLAR_BEAM, start, end, 1.0f), 80.0);
    }
}
