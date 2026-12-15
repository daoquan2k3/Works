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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Multi-layered 3D energy beam with bright core cylinder, outer glow sheath, and endpoint flares.
 */
public class BeamEffect extends VfxInstance {

    private Vec3 start;
    private Vec3 end;
    private final float coreRadius;
    private final float outerRadius;
    private final int sides;
    private final ColorGradient gradient;
    private final Rgba coreColor;
    private final float flareSize;
    private final VfxBlendMode blendMode;

    private BeamEffect(Builder builder) {
        super(builder.durationTicks);
        this.start = builder.start;
        this.end = builder.end;
        this.coreRadius = builder.coreRadius;
        this.outerRadius = Math.max(builder.coreRadius + 0.02f, builder.outerRadius);
        this.sides = Math.max(6, builder.sides);
        this.gradient = builder.gradient;
        this.coreColor = builder.coreColor;
        this.flareSize = builder.flareSize;
        this.blendMode = builder.blendMode;
    }

    public static Builder builder(Vec3 start, Vec3 end) {
        return new Builder(start, end);
    }

    public void setEndpoints(Vec3 start, Vec3 end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public void render(PoseStack poseStack, Camera camera, float partialTick) {
        Vec3 delta = end.subtract(start);
        if (delta.lengthSqr() < 1e-6) {
            return;
        }

        float t = progress(partialTick);
        // Quick snap-in, hold, then smooth shrink & fade
        float scaleEnv = t < 0.12f
                ? Easing.EASE_OUT_QUAD.apply(t / 0.12f)
                : 1.0f - Easing.EASE_IN_QUAD.apply((t - 0.12f) / 0.88f);
        float pulse = 1.0f + 0.12f * (float) Math.sin((age + partialTick) * 1.4f);
        float radiusFactor = Math.max(0.02f, scaleEnv * pulse);

        Rgba outerColor = gradient.sample(t);
        outerColor = outerColor.withAlpha(outerColor.a() * scaleEnv);
        Rgba innerColor = coreColor.withAlpha(coreColor.a() * Math.min(1.0f, scaleEnv * 1.15f));

        VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(delta);
        Matrix4f pose = poseStack.last().pose();

        VfxRenderUtils.beginVfxPass(blendMode, false);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            emitCylinder(buffer, pose, basis, coreRadius * radiusFactor, innerColor);
            emitCylinder(buffer, pose, basis, outerRadius * radiusFactor, outerColor);

            VfxRenderUtils.finishAndDraw(buffer);
        } finally {
            VfxRenderUtils.endVfxPass();
        }

        if (flareSize > 0.01f && scaleEnv > 0.05f) {
            renderEndpointFlares(pose, camera, scaleEnv, outerColor, innerColor);
        }
    }

    private void emitCylinder(BufferBuilder buffer, Matrix4f pose,
                              VfxMath.OrthonormalBasis basis, float radius, Rgba color) {
        for (int i = 0; i < sides; i++) {
            double a0 = (i / (double) sides) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) sides) * Math.PI * 2.0;

            Vec3 off0 = basis.right().scale(Math.cos(a0) * radius)
                    .add(basis.up().scale(Math.sin(a0) * radius));
            Vec3 off1 = basis.right().scale(Math.cos(a1) * radius)
                    .add(basis.up().scale(Math.sin(a1) * radius));

            Vec3 s0 = start.add(off0);
            Vec3 s1 = start.add(off1);
            Vec3 e0 = end.add(off0);
            Vec3 e1 = end.add(off1);

            VfxRenderUtils.emitColorQuad(
                    buffer, pose,
                    (float) s0.x, (float) s0.y, (float) s0.z, color,
                    (float) s1.x, (float) s1.y, (float) s1.z, color,
                    (float) e1.x, (float) e1.y, (float) e1.z, color,
                    (float) e0.x, (float) e0.y, (float) e0.z, color
            );
        }
    }

    private void renderEndpointFlares(Matrix4f pose, Camera camera, float scaleEnv,
                                      Rgba outerColor, Rgba innerColor) {
        Quaternionf rot = camera.rotation();
        Vector3f right = new Vector3f(1.0f, 0.0f, 0.0f).rotate(rot);
        Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f).rotate(rot);

        VfxRenderUtils.beginVfxPass(VfxBlendMode.ADDITIVE, true);
        try {
            float outerFlare = flareSize * scaleEnv;
            float innerFlare = outerFlare * 0.5f;

            drawBillboardFlare(pose, start, right, up, outerFlare, outerColor);
            drawBillboardFlare(pose, start, right, up, innerFlare, innerColor);
            drawBillboardFlare(pose, end, right, up, outerFlare * 1.25f, outerColor);
            drawBillboardFlare(pose, end, right, up, innerFlare * 1.25f, innerColor);
        } finally {
            VfxRenderUtils.endVfxPass();
        }
    }

    private static void drawBillboardFlare(Matrix4f pose, Vec3 center, Vector3f right, Vector3f up,
                                           float size, Rgba color) {
        float rx = right.x * size, ry = right.y * size, rz = right.z * size;
        float ux = up.x * size, uy = up.y * size, uz = up.z * size;
        float cx = (float) center.x, cy = (float) center.y, cz = (float) center.z;
        VfxRenderUtils.drawSingleGlowQuad(
                pose,
                cx - rx - ux, cy - ry - uy, cz - rz - uz,
                cx + rx - ux, cy + ry - uy, cz + rz - uz,
                cx + rx + ux, cy + ry + uy, cz + rz + uz,
                cx - rx + ux, cy - ry + uy, cz - rz + uz,
                color
        );
    }

    public static final class Builder {
        private final Vec3 start;
        private final Vec3 end;
        private float coreRadius = 0.12f;
        private float outerRadius = 0.36f;
        private int sides = 10;
        private int durationTicks = 18;
        private float flareSize = 1.1f;
        private ColorGradient gradient = ColorGradient.twoTone(
                Rgba.of(1.0f, 0.78f, 0.25f, 0.85f),
                Rgba.of(1.0f, 0.35f, 0.1f, 0.0f)
        );
        private Rgba coreColor = Rgba.of(1.0f, 0.98f, 0.92f, 0.95f);
        private VfxBlendMode blendMode = VfxBlendMode.ADDITIVE;

        private Builder(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
        }

        public Builder radii(float coreRadius, float outerRadius) {
            this.coreRadius = Math.max(0.02f, coreRadius);
            this.outerRadius = Math.max(this.coreRadius + 0.02f, outerRadius);
            return this;
        }

        public Builder sides(int sides) {
            this.sides = Math.max(6, sides);
            return this;
        }

        public Builder duration(int ticks) {
            this.durationTicks = Math.max(2, ticks);
            return this;
        }

        public Builder flareSize(float flareSize) {
            this.flareSize = Math.max(0.0f, flareSize);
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

        public Builder blendMode(VfxBlendMode blendMode) {
            this.blendMode = blendMode;
            return this;
        }

        public BeamEffect build() {
            return new BeamEffect(this);
        }
    }
}
