package com.arcanevfx.vfx.math;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class VfxMathTest {

    @Test
    void easingBoundariesHold() {
        Easing[] curves = {
                Easing.LINEAR,
                Easing.EASE_IN_QUAD,
                Easing.EASE_OUT_QUAD,
                Easing.EASE_IN_OUT_CUBIC,
                Easing.EASE_OUT_EXPO,
                Easing.SMOOTH_STEP
        };
        for (Easing curve : curves) {
            assertEquals(0.0f, curve.apply(0.0f), 1e-4f);
            assertEquals(1.0f, curve.apply(1.0f), 1e-4f);
            assertEquals(0.0f, curve.apply(-0.5f), 1e-4f);
            assertEquals(1.0f, curve.apply(1.5f), 1e-4f);
        }
        assertEquals(0.0f, Easing.PULSE.apply(0.0f), 1e-4f);
        assertEquals(1.0f, Easing.PULSE.apply(0.5f), 1e-4f);
        assertEquals(0.0f, Easing.PULSE.apply(1.0f), 1e-4f);
    }

    @Test
    void colorGradientInterpolatesAcrossStops() {
        ColorGradient grad = ColorGradient.builder()
                .addStop(0.0f, ColorGradient.Rgba.of(1.0f, 0.0f, 0.0f, 1.0f))
                .addStop(0.5f, ColorGradient.Rgba.of(0.0f, 1.0f, 0.0f, 0.5f))
                .addStop(1.0f, ColorGradient.Rgba.of(0.0f, 0.0f, 1.0f, 0.0f))
                .build();

        ColorGradient.Rgba midFirst = grad.sample(0.25f);
        assertEquals(0.5f, midFirst.r(), 1e-4f);
        assertEquals(0.5f, midFirst.g(), 1e-4f);
        assertEquals(0.75f, midFirst.a(), 1e-4f);

        ColorGradient.Rgba end = grad.sample(2.0f);
        assertEquals(1.0f, end.b(), 1e-4f);
        assertEquals(0.0f, end.a(), 1e-4f);
    }

    @Test
    void orthonormalBasisIsMutuallyPerpendicularAndUnitLength() {
        Vec3[] inputs = {
                new Vec3(1.0, 2.0, -3.0),
                new Vec3(0.0, 1.0, 0.0),
                new Vec3(0.0, -1.0, 0.0),
                new Vec3(0.0, 0.0, 0.0)
        };
        for (Vec3 dir : inputs) {
            VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(dir);
            assertEquals(1.0, basis.right().length(), 1e-6);
            assertEquals(1.0, basis.up().length(), 1e-6);
            assertEquals(1.0, basis.forward().length(), 1e-6);
            assertEquals(0.0, basis.right().dot(basis.up()), 1e-6);
            assertEquals(0.0, basis.right().dot(basis.forward()), 1e-6);
            assertEquals(0.0, basis.up().dot(basis.forward()), 1e-6);
        }
    }

    @Test
    void rotateAroundAxisPreservesLengthAndAngle() {
        Vec3 v = new Vec3(1.0, 0.0, 0.0);
        Vec3 axis = new Vec3(0.0, 1.0, 0.0);
        Vec3 rotated = VfxMath.rotateAroundAxis(v, axis, Math.PI * 0.5);
        assertEquals(0.0, rotated.x, 1e-6);
        assertEquals(0.0, rotated.y, 1e-6);
        assertEquals(-1.0, rotated.z, 1e-6);
        assertEquals(1.0, rotated.length(), 1e-6);
    }

    @Test
    void coneVectorsStayInsideHalfAngle() {
        Random random = new Random(42L);
        Vec3 axis = new Vec3(1.0, 1.0, 0.0).normalize();
        double halfAngle = Math.toRadians(30.0);
        double minCos = Math.cos(halfAngle) - 1e-6;

        for (int i = 0; i < 100; i++) {
            Vec3 sample = VfxMath.randomConeVector(random, axis, halfAngle);
            assertEquals(1.0, sample.length(), 1e-6);
            assertTrue(sample.dot(axis) >= minCos);
        }
    }
}
