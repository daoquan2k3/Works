package com.arcanevfx.vfx.math;

import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Pure math helpers for 3D VFX orientation, splines, random sampling, and interpolation.
 */
public final class VfxMath {

    private static final float EPSILON = 1e-6f;

    private VfxMath() {}

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return new Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t));
    }

    /**
     * Constructs an orthonormal basis (right, up, forward) given a forward direction.
     * Falls back cleanly when forward is nearly parallel to world Y.
     */
    public static OrthonormalBasis buildBasis(Vec3 forwardInput) {
        Vec3 forward = forwardInput.lengthSqr() < 1e-10
                ? new Vec3(0.0, 0.0, 1.0)
                : forwardInput.normalize();
        Vec3 worldUp = Math.abs(forward.y) > 0.98
                ? new Vec3(1.0, 0.0, 0.0)
                : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();
        return new OrthonormalBasis(right, up, forward);
    }

    /**
     * Rotates vector v around unit axis k by angleRad using Rodrigues' rotation formula.
     */
    public static Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, double angleRad) {
        Vec3 k = axis.lengthSqr() < 1e-10 ? new Vec3(0, 1, 0) : axis.normalize();
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        Vec3 cross = k.cross(v);
        double dot = k.dot(v);
        return v.scale(cos)
                .add(cross.scale(sin))
                .add(k.scale(dot * (1.0 - cos)));
    }

    /**
     * Uniformly samples a point on the unit sphere.
     */
    public static Vec3 randomUnitVector(Random random) {
        double z = random.nextDouble() * 2.0 - 1.0;
        double theta = random.nextDouble() * Math.PI * 2.0;
        double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
        return new Vec3(r * Math.cos(theta), z, r * Math.sin(theta));
    }

    /**
     * Samples a direction within a cone of halfAngleRad around axis.
     */
    public static Vec3 randomConeVector(Random random, Vec3 axis, double halfAngleRad) {
        OrthonormalBasis basis = buildBasis(axis);
        double cosMax = Math.cos(Math.max(0.0, Math.min(Math.PI, halfAngleRad)));
        double cosTheta = lerp(cosMax, 1.0, random.nextDouble());
        double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - cosTheta * cosTheta));
        double phi = random.nextDouble() * Math.PI * 2.0;
        return basis.right.scale(sinTheta * Math.cos(phi))
                .add(basis.up.scale(sinTheta * Math.sin(phi)))
                .add(basis.forward.scale(cosTheta))
                .normalize();
    }

    /**
     * Catmull-Rom spline interpolation between p1 and p2 using neighbor control points p0 and p3.
     */
    public static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        double x = 0.5 * ((2.0 * p1.x)
                + (-p0.x + p2.x) * t
                + (2.0 * p0.x - 5.0 * p1.x + 4.0 * p2.x - p3.x) * t2
                + (-p0.x + 3.0 * p1.x - 3.0 * p2.x + p3.x) * t3);
        double y = 0.5 * ((2.0 * p1.y)
                + (-p0.y + p2.y) * t
                + (2.0 * p0.y - 5.0 * p1.y + 4.0 * p2.y - p3.y) * t2
                + (-p0.y + 3.0 * p1.y - 3.0 * p2.y + p3.y) * t3);
        double z = 0.5 * ((2.0 * p1.z)
                + (-p0.z + p2.z) * t
                + (2.0 * p0.z - 5.0 * p1.z + 4.0 * p2.z - p3.z) * t2
                + (-p0.z + 3.0 * p1.z - 3.0 * p2.z + p3.z) * t3);
        return new Vec3(x, y, z);
    }

    public static float safeDivide(float numerator, float denominator, float fallback) {
        return Math.abs(denominator) < EPSILON ? fallback : numerator / denominator;
    }

    public record OrthonormalBasis(Vec3 right, Vec3 up, Vec3 forward) {}
}
