package com.arcanevfx.vfx.effect;

import com.arcanevfx.vfx.core.VfxBlendMode;
import com.arcanevfx.vfx.core.VfxInstance;
import com.arcanevfx.vfx.core.VfxRenderUtils;
import com.arcanevfx.vfx.math.ColorGradient;
import com.arcanevfx.vfx.math.ColorGradient.Rgba;
import com.arcanevfx.vfx.math.VfxMath;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Dynamic 3D billboarded ribbon / trail renderer for weapon swings, projectiles, and orbital streaks.
 */
public class RibbonTrailEffect extends VfxInstance {

    private static final class TrailPoint {
        final Vec3 position;
        int age;
        final int maxAge;

        TrailPoint(Vec3 position, int maxAge) {
            this.position = position;
            this.maxAge = Math.max(1, maxAge);
        }

        float normalizedAge(float partialTick) {
            return Math.min(1.0f, (age + partialTick) / (float) maxAge);
        }
    }

    private final List<TrailPoint> points = new ArrayList<>();
    private final int activeEmissionTicks;
    private final int pointLifetime;
    private final float headWidth;
    private final float tailWidth;
    private final ColorGradient gradient;
    private final VfxBlendMode blendMode;
    private final BiConsumer<RibbonTrailEffect, Integer> pointEmitter;

    private RibbonTrailEffect(Builder builder) {
        super(builder.activeEmissionTicks + builder.pointLifetime + 2);
        this.activeEmissionTicks = builder.activeEmissionTicks;
        this.pointLifetime = builder.pointLifetime;
        this.headWidth = builder.headWidth;
        this.tailWidth = builder.tailWidth;
        this.gradient = builder.gradient;
        this.blendMode = builder.blendMode;
        this.pointEmitter = builder.pointEmitter;
    }

    public static Builder builder() {
        return new Builder();
    }

    public void addPoint(Vec3 position) {
        if (!points.isEmpty()) {
            Vec3 last = points.get(points.size() - 1).position;
            if (last.distanceToSqr(position) < 1e-5) {
                return;
            }
        }
        points.add(new TrailPoint(position, pointLifetime));
    }

    @Override
    protected void onTick() {
        if (age <= activeEmissionTicks && pointEmitter != null) {
            pointEmitter.accept(this, age);
        }

        Iterator<TrailPoint> it = points.iterator();
        while (it.hasNext()) {
            TrailPoint tp = it.next();
            tp.age++;
            if (tp.age >= tp.maxAge) {
                it.remove();
            }
        }
    }

    @Override
    public boolean isAlive() {
        return age <= activeEmissionTicks || points.size() >= 2;
    }

    @Override
    public void render(PoseStack poseStack, Camera camera, float partialTick) {
        if (points.size() < 2) {
            return;
        }

        Vec3 camPos = camera.getPosition();
        Matrix4f pose = poseStack.last().pose();

        int count = points.size();
        Vec3[] leftVerts = new Vec3[count];
        Vec3[] rightVerts = new Vec3[count];
        Rgba[] colors = new Rgba[count];

        for (int i = 0; i < count; i++) {
            TrailPoint curr = points.get(i);
            Vec3 p = curr.position;
            Vec3 prev = i > 0 ? points.get(i - 1).position : p;
            Vec3 next = i < count - 1 ? points.get(i + 1).position : p;
            Vec3 tangent = next.subtract(prev);
            if (tangent.lengthSqr() < 1e-8) {
                tangent = new Vec3(0.0, 1.0, 0.0);
            } else {
                tangent = tangent.normalize();
            }

            Vec3 toCam = camPos.subtract(p);
            Vec3 side = tangent.cross(toCam);
            if (side.lengthSqr() < 1e-8) {
                side = VfxMath.buildBasis(tangent).right();
            } else {
                side = side.normalize();
            }

            // 0 = newest head, 1 = oldest tail
            float lifeT = curr.normalizedAge(partialTick);
            float positionT = 1.0f - (i / (float) (count - 1));
            float t = Math.max(lifeT, positionT * 0.75f);

            float halfWidth = VfxMath.lerp(headWidth, tailWidth, t) * 0.5f;
            leftVerts[i] = p.add(side.scale(halfWidth));
            rightVerts[i] = p.subtract(side.scale(halfWidth));
            colors[i] = gradient.sample(lifeT);
        }

        VfxRenderUtils.beginVfxPass(blendMode, false);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            for (int i = 0; i < count - 1; i++) {
                VfxRenderUtils.emitColorQuad(
                        buffer, pose,
                        (float) leftVerts[i].x, (float) leftVerts[i].y, (float) leftVerts[i].z, colors[i],
                        (float) rightVerts[i].x, (float) rightVerts[i].y, (float) rightVerts[i].z, colors[i],
                        (float) rightVerts[i + 1].x, (float) rightVerts[i + 1].y, (float) rightVerts[i + 1].z, colors[i + 1],
                        (float) leftVerts[i + 1].x, (float) leftVerts[i + 1].y, (float) leftVerts[i + 1].z, colors[i + 1]
                );
            }

            VfxRenderUtils.finishAndDraw(buffer);
        } finally {
            VfxRenderUtils.endVfxPass();
        }
    }

    public static final class Builder {
        private int activeEmissionTicks = 12;
        private int pointLifetime = 10;
        private float headWidth = 0.45f;
        private float tailWidth = 0.02f;
        private ColorGradient gradient = ColorGradient.builder()
                .addStop(0.0f, Rgba.of(1.0f, 0.95f, 0.85f, 0.95f))
                .addStop(0.35f, Rgba.of(0.95f, 0.25f, 0.35f, 0.75f))
                .addStop(1.0f, Rgba.of(0.55f, 0.05f, 0.15f, 0.0f))
                .build();
        private VfxBlendMode blendMode = VfxBlendMode.ADDITIVE;
        private BiConsumer<RibbonTrailEffect, Integer> pointEmitter;

        private Builder() {}

        public Builder emissionTicks(int ticks) {
            this.activeEmissionTicks = Math.max(1, ticks);
            return this;
        }

        public Builder pointLifetime(int ticks) {
            this.pointLifetime = Math.max(2, ticks);
            return this;
        }

        public Builder width(float headWidth, float tailWidth) {
            this.headWidth = headWidth;
            this.tailWidth = tailWidth;
            return this;
        }

        public Builder gradient(ColorGradient gradient) {
            this.gradient = gradient;
            return this;
        }

        public Builder blendMode(VfxBlendMode blendMode) {
            this.blendMode = blendMode;
            return this;
        }

        public Builder emitter(BiConsumer<RibbonTrailEffect, Integer> pointEmitter) {
            this.pointEmitter = pointEmitter;
            return this;
        }

        public RibbonTrailEffect build() {
            return new RibbonTrailEffect(this);
        }
    }
}
