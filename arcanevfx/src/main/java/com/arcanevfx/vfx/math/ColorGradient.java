package com.arcanevfx.vfx.math;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * RGBA color gradient with arbitrary normalized stops in [0, 1].
 */
public final class ColorGradient {

    public record Rgba(float r, float g, float b, float a) {
        public static Rgba fromHex(int argb) {
            float a = ((argb >>> 24) & 0xFF) / 255.0f;
            float r = ((argb >>> 16) & 0xFF) / 255.0f;
            float g = ((argb >>> 8) & 0xFF) / 255.0f;
            float b = (argb & 0xFF) / 255.0f;
            return new Rgba(r, g, b, a);
        }

        public static Rgba of(float r, float g, float b, float a) {
            return new Rgba(
                    Easing.clamp01(r),
                    Easing.clamp01(g),
                    Easing.clamp01(b),
                    Easing.clamp01(a)
            );
        }

        public Rgba withAlpha(float alpha) {
            return new Rgba(r, g, b, Easing.clamp01(alpha));
        }

        public static Rgba lerp(Rgba start, Rgba end, float t) {
            float k = Easing.clamp01(t);
            return new Rgba(
                    VfxMath.lerp(start.r, end.r, k),
                    VfxMath.lerp(start.g, end.g, k),
                    VfxMath.lerp(start.b, end.b, k),
                    VfxMath.lerp(start.a, end.a, k)
            );
        }
    }

    private record Stop(float position, Rgba color) {}

    private final List<Stop> stops;

    private ColorGradient(List<Stop> stops) {
        if (stops.isEmpty()) {
            throw new IllegalArgumentException("ColorGradient requires at least one color stop");
        }
        this.stops = List.copyOf(stops);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static ColorGradient solid(Rgba color) {
        return builder().addStop(0.0f, color).build();
    }

    public static ColorGradient twoTone(Rgba start, Rgba end) {
        return builder().addStop(0.0f, start).addStop(1.0f, end).build();
    }

    public Rgba sample(float t) {
        float x = Easing.clamp01(t);
        if (stops.size() == 1 || x <= stops.get(0).position) {
            return stops.get(0).color;
        }
        Stop last = stops.get(stops.size() - 1);
        if (x >= last.position) {
            return last.color;
        }
        for (int i = 0; i < stops.size() - 1; i++) {
            Stop a = stops.get(i);
            Stop b = stops.get(i + 1);
            if (x >= a.position && x <= b.position) {
                float span = b.position - a.position;
                float localT = span <= 1e-6f ? 0.0f : (x - a.position) / span;
                return Rgba.lerp(a.color, b.color, localT);
            }
        }
        return last.color;
    }

    public static final class Builder {
        private final List<Stop> stops = new ArrayList<>();

        public Builder addStop(float position, Rgba color) {
            stops.add(new Stop(Easing.clamp01(position), color));
            return this;
        }

        public Builder addHexStop(float position, int argb) {
            return addStop(position, Rgba.fromHex(argb));
        }

        public ColorGradient build() {
            stops.sort(Comparator.comparingDouble(Stop::position));
            return new ColorGradient(stops);
        }
    }
}
