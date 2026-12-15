package com.arcanevfx.vfx.math;

/**
 * Standard easing curves for VFX animation over normalized lifetime t in [0, 1].
 */
@FunctionalInterface
public interface Easing {

    float apply(float t);

    Easing LINEAR = t -> clamp01(t);

    Easing EASE_IN_QUAD = t -> {
        float x = clamp01(t);
        return x * x;
    };

    Easing EASE_OUT_QUAD = t -> {
        float x = clamp01(t);
        return 1.0f - (1.0f - x) * (1.0f - x);
    };

    Easing EASE_IN_OUT_CUBIC = t -> {
        float x = clamp01(t);
        return x < 0.5f ? 4.0f * x * x * x : 1.0f - (float) Math.pow(-2.0f * x + 2.0f, 3) / 2.0f;
    };

    Easing EASE_OUT_EXPO = t -> {
        float x = clamp01(t);
        return x >= 1.0f ? 1.0f : 1.0f - (float) Math.pow(2.0, -10.0 * x);
    };

    Easing EASE_OUT_BACK = t -> {
        float x = clamp01(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        float u = x - 1.0f;
        return 1.0f + c3 * u * u * u + c1 * u * u;
    };

    Easing SMOOTH_STEP = t -> {
        float x = clamp01(t);
        return x * x * (3.0f - 2.0f * x);
    };

    /**
     * Smooth bell curve: 0 at t=0, 1 at t=0.5, 0 at t=1.
     */
    Easing PULSE = t -> {
        float x = clamp01(t);
        return (float) Math.sin(x * Math.PI);
    };

    static float clamp01(float value) {
        if (value <= 0.0f) return 0.0f;
        if (value >= 1.0f) return 1.0f;
        return value;
    }
}
