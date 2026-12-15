package com.arcanevfx.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;

/**
 * Shared server-side target acquisition, damage, and knockback helpers for skills.
 */
public final class SkillDamageUtils {

    private SkillDamageUtils() {}

    public static List<LivingEntity> findEntitiesInRadius(ServerLevel level, Vec3 center,
                                                          double radius, ServerPlayer caster) {
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        double rSqr = radius * radius;
        Predicate<LivingEntity> filter = entity ->
                entity != caster && entity.isAlive() && !entity.isSpectator()
                        && entity.position().add(0, entity.getBbHeight() * 0.5, 0).distanceToSqr(center) <= rSqr;
        return level.getEntitiesOfClass(LivingEntity.class, box, filter);
    }

    public static void damageCone(ServerLevel level, ServerPlayer caster, Vec3 origin, Vec3 forward,
                                  double range, double minDot, float damage, double knockback) {
        Vec3 dir = forward.normalize();
        for (LivingEntity target : findEntitiesInRadius(level, origin, range, caster)) {
            Vec3 toTarget = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(origin);
            double dist = toTarget.length();
            if (dist < 1e-4) {
                continue;
            }
            if (toTarget.scale(1.0 / dist).dot(dir) >= minDot) {
                applyHit(caster, target, damage, toTarget.scale(1.0 / dist), knockback);
            }
        }
    }

    public static void damageSegment(ServerLevel level, ServerPlayer caster, Vec3 start, Vec3 end,
                                     double hitRadius, float damage, double knockback) {
        Vec3 segment = end.subtract(start);
        double segLenSqr = segment.lengthSqr();
        if (segLenSqr < 1e-6) {
            return;
        }
        AABB box = new AABB(start, end).inflate(hitRadius);
        double hitRadiusSqr = hitRadius * hitRadius;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != caster && e.isAlive() && !e.isSpectator())) {
            Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
            double proj = Math.max(0.0, Math.min(1.0, center.subtract(start).dot(segment) / segLenSqr));
            Vec3 closest = start.add(segment.scale(proj));
            if (center.distanceToSqr(closest) <= hitRadiusSqr) {
                applyHit(caster, target, damage, segment.normalize(), knockback);
            }
        }
    }

    public static void damageSphere(ServerLevel level, ServerPlayer caster, Vec3 center,
                                    double radius, float damage, double knockback) {
        for (LivingEntity target : findEntitiesInRadius(level, center, radius, caster)) {
            Vec3 push = target.position().subtract(center);
            Vec3 dir = push.lengthSqr() < 1e-5 ? new Vec3(0, 1, 0) : push.normalize();
            applyHit(caster, target, damage, dir, knockback);
        }
    }

    private static void applyHit(ServerPlayer caster, LivingEntity target, float damage,
                                 Vec3 knockDir, double knockback) {
        target.hurt(caster.damageSources().playerAttack(caster), damage);
        if (knockback > 0.0) {
            target.push(knockDir.x * knockback, Math.max(0.18, knockDir.y * knockback * 0.5 + 0.15), knockDir.z * knockback);
            target.hurtMarked = true;
        }
    }
}
