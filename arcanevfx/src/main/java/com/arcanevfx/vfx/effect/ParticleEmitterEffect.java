package com.arcanevfx.vfx.effect;

import com.arcanevfx.Config;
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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Custom GPU-batched billboard particle emitter with burst/continuous emission,
 * shape distribution, drag/gravity physics, and color/size curves.
 */
public class ParticleEmitterEffect extends VfxInstance {

    public enum EmissionShape {
        POINT,
        SPHERE,
        CONE,
        RING
    }

    private static final class Particle {
        Vec3 prevPos;
        Vec3 pos;
        Vec3 vel;
        float drag;
        float gravity;
        float startSize;
        float endSize;
        float roll;
        float spin;
        int age;
        final int maxAge;

        Particle(Vec3 pos, Vec3 vel, float drag, float gravity,
                 float startSize, float endSize, float roll, float spin, int maxAge) {
            this.prevPos = pos;
            this.pos = pos;
            this.vel = vel;
            this.drag = drag;
            this.gravity = gravity;
            this.startSize = startSize;
            this.endSize = endSize;
            this.roll = roll;
            this.spin = spin;
            this.maxAge = Math.max(1, maxAge);
        }
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    private Vec3 origin;
    private final Vec3 axis;
    private final EmissionShape shape;
    private final double shapeRadius;
    private final double coneHalfAngleRad;
    private final int burstCount;
    private final int emitPerTick;
    private final int emitDurationTicks;
    private final double minSpeed;
    private final double maxSpeed;
    private final float drag;
    private final float gravity;
    private final int minParticleAge;
    private final int maxParticleAge;
    private final float startSize;
    private final float endSize;
    private final float maxSpin;
    private final ColorGradient gradient;
    private final Easing sizeEasing;
    private final VfxBlendMode blendMode;

    private boolean burstDone = false;

    private ParticleEmitterEffect(Builder builder) {
        super(builder.emitDurationTicks + builder.maxParticleAge + 2);
        this.origin = builder.origin;
        this.axis = builder.axis.lengthSqr() < 1e-8 ? new Vec3(0, 1, 0) : builder.axis.normalize();
        this.shape = builder.shape;
        this.shapeRadius = builder.shapeRadius;
        this.coneHalfAngleRad = builder.coneHalfAngleRad;
        this.burstCount = builder.burstCount;
        this.emitPerTick = builder.emitPerTick;
        this.emitDurationTicks = builder.emitDurationTicks;
        this.minSpeed = builder.minSpeed;
        this.maxSpeed = builder.maxSpeed;
        this.drag = builder.drag;
        this.gravity = builder.gravity;
        this.minParticleAge = builder.minParticleAge;
        this.maxParticleAge = Math.max(builder.minParticleAge, builder.maxParticleAge);
        this.startSize = builder.startSize;
        this.endSize = builder.endSize;
        this.maxSpin = builder.maxSpin;
        this.gradient = builder.gradient;
        this.sizeEasing = builder.sizeEasing;
        this.blendMode = builder.blendMode;
    }

    public static Builder builder(Vec3 origin) {
        return new Builder(origin);
    }

    public void setOrigin(Vec3 origin) {
        this.origin = origin;
    }

    @Override
    protected void onTick() {
        double density = Math.max(0.1, Config.particleDensityMultiplier);
        if (!burstDone && burstCount > 0) {
            burstDone = true;
            int count = Math.max(1, (int) Math.round(burstCount * density));
            for (int i = 0; i < count; i++) {
                spawnParticle();
            }
        }
        if (age <= emitDurationTicks && emitPerTick > 0) {
            int count = Math.max(1, (int) Math.round(emitPerTick * density));
            for (int i = 0; i < count; i++) {
                spawnParticle();
            }
        }

        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.prevPos = p.pos;
            p.vel = p.vel.scale(p.drag).add(0.0, -p.gravity, 0.0);
            p.pos = p.pos.add(p.vel);
            p.roll += p.spin;
            p.age++;
            if (p.age >= p.maxAge) {
                it.remove();
            }
        }
    }

    @Override
    public boolean isAlive() {
        return age <= emitDurationTicks || !particles.isEmpty();
    }

    private void spawnParticle() {
        Vec3 spawnOffset = Vec3.ZERO;
        Vec3 dir;

        switch (shape) {
            case POINT -> dir = VfxMath.randomUnitVector(random);
            case SPHERE -> {
                dir = VfxMath.randomUnitVector(random);
                spawnOffset = dir.scale(shapeRadius * Math.cbrt(random.nextDouble()));
            }
            case CONE -> {
                dir = VfxMath.randomConeVector(random, axis, coneHalfAngleRad);
                if (shapeRadius > 0.0) {
                    VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(axis);
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double r = shapeRadius * Math.sqrt(random.nextDouble());
                    spawnOffset = basis.right().scale(Math.cos(angle) * r)
                            .add(basis.up().scale(Math.sin(angle) * r));
                }
            }
            case RING -> {
                VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(axis);
                double angle = random.nextDouble() * Math.PI * 2.0;
                Vec3 radial = basis.right().scale(Math.cos(angle))
                        .add(basis.up().scale(Math.sin(angle)));
                spawnOffset = radial.scale(shapeRadius);
                dir = radial.add(axis.scale((random.nextDouble() - 0.5) * 0.35)).normalize();
            }
            default -> dir = VfxMath.randomUnitVector(random);
        }

        double speed = VfxMath.lerp(minSpeed, maxSpeed, random.nextDouble());
        int life = minParticleAge + random.nextInt(Math.max(1, maxParticleAge - minParticleAge + 1));
        float spin = (random.nextFloat() * 2.0f - 1.0f) * maxSpin;
        float roll = random.nextFloat() * (float) (Math.PI * 2.0);
        float sizeVariance = 0.8f + random.nextFloat() * 0.4f;

        particles.add(new Particle(
                origin.add(spawnOffset),
                dir.scale(speed),
                drag,
                gravity,
                startSize * sizeVariance,
                endSize * sizeVariance,
                roll,
                spin,
                life
        ));
    }

    @Override
    public void render(PoseStack poseStack, Camera camera, float partialTick) {
        if (particles.isEmpty()) {
            return;
        }

        Quaternionf camRot = camera.rotation();
        Vector3f baseRight = new Vector3f(1.0f, 0.0f, 0.0f).rotate(camRot);
        Vector3f baseUp = new Vector3f(0.0f, 1.0f, 0.0f).rotate(camRot);
        Matrix4f pose = poseStack.last().pose();

        VfxRenderUtils.beginVfxPass(blendMode, true);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (Particle p : particles) {
                float t = Math.min(1.0f, (p.age + partialTick) / (float) p.maxAge);
                Rgba color = gradient.sample(t);
                if (color.a() <= 0.004f) {
                    continue;
                }

                float size = VfxMath.lerp(p.startSize, p.endSize, sizeEasing.apply(t));
                if (size <= 0.001f) {
                    continue;
                }

                double px = VfxMath.lerp(p.prevPos.x, p.pos.x, partialTick);
                double py = VfxMath.lerp(p.prevPos.y, p.pos.y, partialTick);
                double pz = VfxMath.lerp(p.prevPos.z, p.pos.z, partialTick);

                float angle = p.roll + p.spin * partialTick;
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);

                float rx = (baseRight.x * cos + baseUp.x * sin) * size;
                float ry = (baseRight.y * cos + baseUp.y * sin) * size;
                float rz = (baseRight.z * cos + baseUp.z * sin) * size;

                float ux = (baseUp.x * cos - baseRight.x * sin) * size;
                float uy = (baseUp.y * cos - baseRight.y * sin) * size;
                float uz = (baseUp.z * cos - baseRight.z * sin) * size;

                float cx = (float) px;
                float cy = (float) py;
                float cz = (float) pz;

                float x0 = cx - rx - ux, y0 = cy - ry - uy, z0 = cz - rz - uz;
                float x1 = cx + rx - ux, y1 = cy + ry - uy, z1 = cz + rz - uz;
                float x2 = cx + rx + ux, y2 = cy + ry + uy, z2 = cz + rz + uz;
                float x3 = cx - rx + ux, y3 = cy - ry + uy, z3 = cz - rz + uz;

                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x0, y0, z0, 0.0f, 0.0f, color);
                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x1, y1, z1, 1.0f, 0.0f, color);
                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x2, y2, z2, 1.0f, 1.0f, color);

                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x0, y0, z0, 0.0f, 0.0f, color);
                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x2, y2, z2, 1.0f, 1.0f, color);
                VfxRenderUtils.emitPosTexColorVertex(buffer, pose, x3, y3, z3, 0.0f, 1.0f, color);
            }

            VfxRenderUtils.finishAndDraw(buffer);
        } finally {
            VfxRenderUtils.endVfxPass();
        }
    }

    public static final class Builder {
        private final Vec3 origin;
        private Vec3 axis = new Vec3(0.0, 1.0, 0.0);
        private EmissionShape shape = EmissionShape.SPHERE;
        private double shapeRadius = 0.2;
        private double coneHalfAngleRad = Math.toRadians(35.0);
        private int burstCount = 24;
        private int emitPerTick = 0;
        private int emitDurationTicks = 1;
        private double minSpeed = 0.08;
        private double maxSpeed = 0.28;
        private float drag = 0.92f;
        private float gravity = 0.005f;
        private int minParticleAge = 12;
        private int maxParticleAge = 24;
        private float startSize = 0.25f;
        private float endSize = 0.02f;
        private float maxSpin = 0.12f;
        private ColorGradient gradient = ColorGradient.twoTone(
                Rgba.of(1.0f, 0.85f, 0.4f, 1.0f),
                Rgba.of(1.0f, 0.25f, 0.1f, 0.0f)
        );
        private Easing sizeEasing = Easing.EASE_OUT_QUAD;
        private VfxBlendMode blendMode = VfxBlendMode.ADDITIVE;

        private Builder(Vec3 origin) {
            this.origin = origin;
        }

        public Builder axis(Vec3 axis) {
            this.axis = axis;
            return this;
        }

        public Builder shape(EmissionShape shape, double radius) {
            this.shape = shape;
            this.shapeRadius = Math.max(0.0, radius);
            return this;
        }

        public Builder coneAngleDegrees(double halfAngleDegrees) {
            this.coneHalfAngleRad = Math.toRadians(halfAngleDegrees);
            return this;
        }

        public Builder burst(int count) {
            this.burstCount = Math.max(0, count);
            return this;
        }

        public Builder continuous(int perTick, int durationTicks) {
            this.emitPerTick = Math.max(0, perTick);
            this.emitDurationTicks = Math.max(1, durationTicks);
            return this;
        }

        public Builder speed(double min, double max) {
            this.minSpeed = min;
            this.maxSpeed = Math.max(min, max);
            return this;
        }

        public Builder physics(float drag, float gravity) {
            this.drag = drag;
            this.gravity = gravity;
            return this;
        }

        public Builder particleAge(int minTicks, int maxTicks) {
            this.minParticleAge = Math.max(1, minTicks);
            this.maxParticleAge = Math.max(this.minParticleAge, maxTicks);
            return this;
        }

        public Builder size(float start, float end) {
            this.startSize = start;
            this.endSize = end;
            return this;
        }

        public Builder maxSpin(float spin) {
            this.maxSpin = Math.abs(spin);
            return this;
        }

        public Builder gradient(ColorGradient gradient) {
            this.gradient = gradient;
            return this;
        }

        public Builder sizeEasing(Easing easing) {
            this.sizeEasing = easing;
            return this;
        }

        public Builder blendMode(VfxBlendMode blendMode) {
            this.blendMode = blendMode;
            return this;
        }

        public ParticleEmitterEffect build() {
            return new ParticleEmitterEffect(this);
        }
    }
}
