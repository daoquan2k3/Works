package com.arcanevfx.vfx.effect;

import com.arcanevfx.vfx.core.VfxBlendMode;
import com.arcanevfx.vfx.core.VfxInstance;
import com.arcanevfx.vfx.core.VfxRenderUtils;
import com.arcanevfx.vfx.math.ColorGradient;
import com.arcanevfx.vfx.math.ColorGradient.Rgba;
import com.arcanevfx.vfx.math.Easing;
import com.arcanevfx.vfx.math.VfxMath;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Procedural 3D crescent slash-arc renderer with animated sweep, tapered ends, and dual-layer edge glow.
 */
public class SlashArcEffect extends VfxInstance {

    private final Vec3 origin;
    private final Vec3 planeRight;
    private final Vec3 planeForward;
    private final float innerRadius;
    private final float outerRadius;
    private final float startAngleRad;
    private final float endAngleRad;
    private final float travelDistance;
    private final int segments;
    private final ColorGradient gradient;
    private final Rgba coreColor;
    private final Easing sweepEasing;
    private final VfxBlendMode blendMode;

    private SlashArcEffect(Builder builder) {
        super(builder.durationTicks);
        this.origin = builder.origin;
        VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(builder.forward);
        double cosRoll = Math.cos(builder.rollRad);
        double sinRoll = Math.sin(builder.rollRad);
        this.planeRight = basis.right().scale(cosRoll).add(basis.up().scale(sinRoll)).normalize();
        this.planeForward = basis.forward();
        this.innerRadius = builder.innerRadius;
        this.outerRadius = Math.max(builder.innerRadius + 0.05f, builder.outerRadius);
        this.startAngleRad = builder.startAngleRad;
        this.endAngleRad = builder.endAngleRad;
        this.travelDistance = builder.travelDistance;
        this.segments = Math.max(8, builder.segments);
        this.gradient = builder.gradient;
        this.coreColor = builder.coreColor;
        this.sweepEasing = builder.sweepEasing;
        this.blendMode = builder.blendMode;
    }

    public static Builder builder(Vec3 origin, Vec3 forward) {
        return new Builder(origin, forward);
    }

    @Override
    public void render(PoseStack poseStack, Camera camera, float partialTick) {
        float t = progress(partialTick);
        float headT = sweepEasing.apply(Math.min(1.0f, t * 1.45f));
        float tailT = Easing.EASE_IN_QUAD.apply(Math.max(0.0f, (t - 0.15f) / 0.85f));
        if (headT - tailT <= 0.01f) {
            return;
        }

        float fadeAlpha = 1.0f - Easing.EASE_IN_QUAD.apply(Math.max(0.0f, (t - 0.35f) / 0.65f));
        Rgba baseColor = gradient.sample(t);
        Rgba outerGlow = baseColor.withAlpha(baseColor.a() * fadeAlpha);
        Rgba innerFade = baseColor.withAlpha(0.0f);
        Rgba coreEdge = coreColor.withAlpha(coreColor.a() * fadeAlpha);

        Vec3 center = origin.add(planeForward.scale(travelDistance * Easing.EASE_OUT_QUAD.apply(t)));
        float radiusScale = 0.88f + 0.18f * Easing.EASE_OUT_QUAD.apply(t);

        Matrix4f pose = poseStack.last().pose();
        VfxRenderUtils.beginVfxPass(blendMode, false);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            for (int i = 0; i < segments; i++) {
                float u0 = i / (float) segments;
                float u1 = (i + 1) / (float) segments;

                float f0 = VfxMath.lerp(tailT, headT, u0);
                float f1 = VfxMath.lerp(tailT, headT, u1);

                float a0 = VfxMath.lerp(startAngleRad, endAngleRad, f0);
                float a1 = VfxMath.lerp(startAngleRad, endAngleRad, f1);

                // Crescent taper: narrow at tail and tip, widest in middle
                float taper0 = (float) Math.sin(u0 * Math.PI);
                float taper1 = (float) Math.sin(u1 * Math.PI);

                float bandWidth = outerRadius - innerRadius;
                float rOuter0 = outerRadius * radiusScale;
                float rOuter1 = outerRadius * radiusScale;
                float rInner0 = rOuter0 - bandWidth * (0.15f + 0.85f * taper0);
                float rInner1 = rOuter1 - bandWidth * (0.15f + 0.85f * taper1);
                float rCore0 = rOuter0 - bandWidth * 0.22f * taper0;
                float rCore1 = rOuter1 - bandWidth * 0.22f * taper1;

                Vec3 dir0 = arcDir(a0);
                Vec3 dir1 = arcDir(a1);

                Vec3 in0 = center.add(dir0.scale(rInner0));
                Vec3 in1 = center.add(dir1.scale(rInner1));
                Vec3 mid0 = center.add(dir0.scale(rCore0));
                Vec3 mid1 = center.add(dir1.scale(rCore1));
                Vec3 out0 = center.add(dir0.scale(rOuter0));
                Vec3 out1 = center.add(dir1.scale(rOuter1));

                Rgba aura0 = outerGlow.withAlpha(outerGlow.a() * (0.25f + 0.75f * taper0));
                Rgba aura1 = outerGlow.withAlpha(outerGlow.a() * (0.25f + 0.75f * taper1));
                Rgba edge0 = coreEdge.withAlpha(coreEdge.a() * taper0);
                Rgba edge1 = coreEdge.withAlpha(coreEdge.a() * taper1);

                // Outer translucent/glowing crescent body
                VfxRenderUtils.emitColorQuad(
                        buffer, pose,
                        (float) in0.x, (float) in0.y, (float) in0.z, innerFade,
                        (float) mid0.x, (float) mid0.y, (float) mid0.z, aura0,
                        (float) mid1.x, (float) mid1.y, (float) mid1.z, aura1,
                        (float) in1.x, (float) in1.y, (float) in1.z, innerFade
                );

                // Bright razor leading edge
                VfxRenderUtils.emitColorQuad(
                        buffer, pose,
                        (float) mid0.x, (float) mid0.y, (float) mid0.z, aura0,
                        (float) out0.x, (float) out0.y, (float) out0.z, edge0,
                        (float) out1.x, (float) out1.y, (float) out1.z, edge1,
                        (float) mid1.x, (float) mid1.y, (float) mid1.z, aura1
                );
            }

            VfxRenderUtils.finishAndDraw(buffer);
        } finally {
            VfxRenderUtils.endVfxPass();
        }
    }

    private Vec3 arcDir(float angleRad) {
        return planeForward.scale(Math.cos(angleRad)).add(planeRight.scale(Math.sin(angleRad)));
    }

    public static final class Builder {
        private final Vec3 origin;
        private final Vec3 forward;
        private float rollRad = 0.0f;
        private float innerRadius = 1.4f;
        private float outerRadius = 2.8f;
        private float startAngleRad = (float) Math.toRadians(-105.0);
        private float endAngleRad = (float) Math.toRadians(105.0);
        private float travelDistance = 1.2f;
        private int durationTicks = 10;
        private int segments = 28;
        private ColorGradient gradient = ColorGradient.twoTone(
                Rgba.of(1.0f, 0.35f, 0.25f, 0.95f),
                Rgba.of(0.85f, 0.05f, 0.25f, 0.0f)
        );
        private Rgba coreColor = Rgba.of(1.0f, 0.95f, 0.9f, 1.0f);
        private Easing sweepEasing = Easing.EASE_OUT_EXPO;
        private VfxBlendMode blendMode = VfxBlendMode.ADDITIVE;

        private Builder(Vec3 origin, Vec3 forward) {
            this.origin = origin;
            this.forward = forward;
        }

        public Builder rollDegrees(float rollDegrees) {
            this.rollRad = (float) Math.toRadians(rollDegrees);
            return this;
        }

        public Builder radius(float inner, float outer) {
            this.innerRadius = Math.max(0.05f, inner);
            this.outerRadius = Math.max(this.innerRadius + 0.05f, outer);
            return this;
        }

        public Builder angleDegrees(float startDeg, float endDeg) {
            this.startAngleRad = (float) Math.toRadians(startDeg);
            this.endAngleRad = (float) Math.toRadians(endDeg);
            return this;
        }

        public Builder travelDistance(float distance) {
            this.travelDistance = distance;
            return this;
        }

        public Builder duration(int ticks) {
            this.durationTicks = Math.max(2, ticks);
            return this;
        }

        public Builder segments(int segments) {
            this.segments = Math.max(8, segments);
            return this;
        }

        public Builder gradient(ColorGradient gradient) {
            this.gradient = gradient;
            return this;
        }

        public Builder coreColor(Rgba coreColor) {
            this.coreColor = coreColor;
            return this;
        }

        public Builder sweepEasing(Easing sweepEasing) {
            this.sweepEasing = sweepEasing;
            return this;
        }

        public Builder blendMode(VfxBlendMode blendMode) {
            this.blendMode = blendMode;
            return this;
        }

        public SlashArcEffect build() {
            return new SlashArcEffect(this);
        }
    }
}
