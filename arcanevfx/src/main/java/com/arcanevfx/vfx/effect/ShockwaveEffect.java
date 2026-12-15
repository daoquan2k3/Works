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
 * Expanding 3D shockwave ring or energy dome mesh with customizable orientation and easing.
 */
public class ShockwaveEffect extends VfxInstance {

    public enum Shape {
        RING,
        DOME
    }

    private final Vec3 origin;
    private final VfxMath.OrthonormalBasis basis;
    private final Shape shape;
    private final float startRadius;
    private final float endRadius;
    private final float ringWidth;
    private final float ringHeight;
    private final int radialSegments;
    private final ColorGradient gradient;
    private final Easing expansionEasing;
    private final VfxBlendMode blendMode;

    private ShockwaveEffect(Builder builder) {
        super(builder.durationTicks);
        this.origin = builder.origin;
        this.basis = VfxMath.buildBasis(builder.normal);
        this.shape = builder.shape;
        this.startRadius = builder.startRadius;
        this.endRadius = Math.max(builder.startRadius + 0.1f, builder.endRadius);
        this.ringWidth = builder.ringWidth;
        this.ringHeight = builder.ringHeight;
        this.radialSegments = Math.max(12, builder.radialSegments);
        this.gradient = builder.gradient;
        this.expansionEasing = builder.expansionEasing;
        this.blendMode = builder.blendMode;
    }

    public static Builder builder(Vec3 origin) {
        return new Builder(origin);
    }

    @Override
    public void render(PoseStack poseStack, Camera camera, float partialTick) {
        float t = progress(partialTick);
        float eased = expansionEasing.apply(t);
        float radius = VfxMath.lerp(startRadius, endRadius, eased);
        float fade = 1.0f - Easing.EASE_IN_QUAD.apply(t);
        Rgba color = gradient.sample(t);
        Rgba mainColor = color.withAlpha(color.a() * fade);
        if (mainColor.a() <= 0.004f) {
            return;
        }

        Matrix4f pose = poseStack.last().pose();
        VfxRenderUtils.beginVfxPass(blendMode, false);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            if (shape == Shape.RING) {
                renderRing(buffer, pose, radius, t, mainColor);
            } else {
                renderDome(buffer, pose, radius, mainColor);
            }

            VfxRenderUtils.finishAndDraw(buffer);
        } finally {
            VfxRenderUtils.endVfxPass();
        }
    }

    private void renderRing(BufferBuilder buffer, Matrix4f pose, float outerRadius, float t, Rgba color) {
        float thickness = Math.max(0.08f, ringWidth * (1.0f - t * 0.55f));
        float innerRadius = Math.max(0.05f, outerRadius - thickness);
        float height = ringHeight * (1.0f - t * 0.6f);
        Rgba transparent = color.withAlpha(0.0f);

        for (int i = 0; i < radialSegments; i++) {
            double a0 = (i / (double) radialSegments) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) radialSegments) * Math.PI * 2.0;

            Vec3 dir0 = planeDir(a0);
            Vec3 dir1 = planeDir(a1);

            Vec3 in0 = origin.add(dir0.scale(innerRadius));
            Vec3 in1 = origin.add(dir1.scale(innerRadius));
            Vec3 out0 = origin.add(dir0.scale(outerRadius));
            Vec3 out1 = origin.add(dir1.scale(outerRadius));

            // Flat expanding wave disc
            VfxRenderUtils.emitColorQuad(
                    buffer, pose,
                    (float) in0.x, (float) in0.y, (float) in0.z, transparent,
                    (float) out0.x, (float) out0.y, (float) out0.z, color,
                    (float) out1.x, (float) out1.y, (float) out1.z, color,
                    (float) in1.x, (float) in1.y, (float) in1.z, transparent
            );

            // Optional vertical energy wall along the shockwave rim
            if (height > 0.01f) {
                Vec3 top0 = out0.add(basis.forward().scale(height));
                Vec3 top1 = out1.add(basis.forward().scale(height));
                VfxRenderUtils.emitColorQuad(
                        buffer, pose,
                        (float) out0.x, (float) out0.y, (float) out0.z, color,
                        (float) top0.x, (float) top0.y, (float) top0.z, transparent,
                        (float) top1.x, (float) top1.y, (float) top1.z, transparent,
                        (float) out1.x, (float) out1.y, (float) out1.z, color
                );
            }
        }
    }

    private void renderDome(BufferBuilder buffer, Matrix4f pose, float radius, Rgba baseColor) {
        int latRings = 7;
        for (int lat = 0; lat < latRings; lat++) {
            double phi0 = (lat / (double) latRings) * (Math.PI * 0.5);
            double phi1 = ((lat + 1) / (double) latRings) * (Math.PI * 0.5);

            float alpha0 = baseColor.a() * (1.0f - (lat / (float) latRings) * 0.65f);
            float alpha1 = baseColor.a() * (1.0f - ((lat + 1) / (float) latRings) * 0.65f);
            Rgba c0 = baseColor.withAlpha(alpha0);
            Rgba c1 = baseColor.withAlpha(alpha1);

            double r0 = Math.cos(phi0) * radius;
            double h0 = Math.sin(phi0) * radius;
            double r1 = Math.cos(phi1) * radius;
            double h1 = Math.sin(phi1) * radius;

            for (int lon = 0; lon < radialSegments; lon++) {
                double theta0 = (lon / (double) radialSegments) * Math.PI * 2.0;
                double theta1 = ((lon + 1) / (double) radialSegments) * Math.PI * 2.0;

                Vec3 d0 = planeDir(theta0);
                Vec3 d1 = planeDir(theta1);

                Vec3 p00 = origin.add(d0.scale(r0)).add(basis.forward().scale(h0));
                Vec3 p10 = origin.add(d1.scale(r0)).add(basis.forward().scale(h0));
                Vec3 p11 = origin.add(d1.scale(r1)).add(basis.forward().scale(h1));
                Vec3 p01 = origin.add(d0.scale(r1)).add(basis.forward().scale(h1));

                VfxRenderUtils.emitColorQuad(
                        buffer, pose,
                        (float) p00.x, (float) p00.y, (float) p00.z, c0,
                        (float) p10.x, (float) p10.y, (float) p10.z, c0,
                        (float) p11.x, (float) p11.y, (float) p11.z, c1,
                        (float) p01.x, (float) p01.y, (float) p01.z, c1
                );
            }
        }
    }

    private Vec3 planeDir(double angleRad) {
        return basis.right().scale(Math.cos(angleRad)).add(basis.up().scale(Math.sin(angleRad)));
    }

    public static final class Builder {
        private final Vec3 origin;
        private Vec3 normal = new Vec3(0.0, 1.0, 0.0);
        private Shape shape = Shape.RING;
        private float startRadius = 0.4f;
        private float endRadius = 5.5f;
        private float ringWidth = 0.85f;
        private float ringHeight = 0.65f;
        private int durationTicks = 16;
        private int radialSegments = 32;
        private ColorGradient gradient = ColorGradient.twoTone(
                Rgba.of(0.55f, 0.85f, 1.0f, 0.9f),
                Rgba.of(0.25f, 0.45f, 1.0f, 0.0f)
        );
        private Easing expansionEasing = Easing.EASE_OUT_EXPO;
        private VfxBlendMode blendMode = VfxBlendMode.ADDITIVE;

        private Builder(Vec3 origin) {
            this.origin = origin;
        }

        public Builder normal(Vec3 normal) {
            this.normal = normal;
            return this;
        }

        public Builder shape(Shape shape) {
            this.shape = shape;
            return this;
        }

        public Builder radius(float start, float end) {
            this.startRadius = Math.max(0.05f, start);
            this.endRadius = Math.max(this.startRadius + 0.1f, end);
            return this;
        }

        public Builder ringDimensions(float width, float height) {
            this.ringWidth = Math.max(0.05f, width);
            this.ringHeight = Math.max(0.0f, height);
            return this;
        }

        public Builder duration(int ticks) {
            this.durationTicks = Math.max(2, ticks);
            return this;
        }

        public Builder segments(int segments) {
            this.radialSegments = Math.max(12, segments);
            return this;
        }

        public Builder gradient(ColorGradient gradient) {
            this.gradient = gradient;
            return this;
        }

        public Builder expansionEasing(Easing easing) {
            this.expansionEasing = easing;
            return this;
        }

        public Builder blendMode(VfxBlendMode blendMode) {
            this.blendMode = blendMode;
            return this;
        }

        public ShockwaveEffect build() {
            return new ShockwaveEffect(this);
        }
    }
}
