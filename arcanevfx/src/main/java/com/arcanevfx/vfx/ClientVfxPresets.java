package com.arcanevfx.vfx;

import com.arcanevfx.vfx.core.VfxManager;
import com.arcanevfx.vfx.effect.BeamEffect;
import com.arcanevfx.vfx.effect.ParticleEmitterEffect;
import com.arcanevfx.vfx.effect.RibbonTrailEffect;
import com.arcanevfx.vfx.effect.ShockwaveEffect;
import com.arcanevfx.vfx.effect.SlashArcEffect;
import com.arcanevfx.vfx.math.ColorGradient;
import com.arcanevfx.vfx.math.ColorGradient.Rgba;
import com.arcanevfx.vfx.math.Easing;
import com.arcanevfx.vfx.math.VfxMath;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Client-only registry mapping VFX preset IDs to composite effect spawners.
 */
public final class ClientVfxPresets {

    private static final Map<ResourceLocation, Consumer<VfxSpawnContext>> PRESETS = new HashMap<>();

    static {
        register(VfxPresetIds.CRIMSON_SLASH, ClientVfxPresets::spawnCrimsonSlash);
        register(VfxPresetIds.SOLAR_BEAM, ClientVfxPresets::spawnSolarBeam);
        register(VfxPresetIds.VOID_NOVA, ClientVfxPresets::spawnVoidNova);

        register(VfxPresetIds.TEST_PARTICLES, ClientVfxPresets::spawnTestParticles);
        register(VfxPresetIds.TEST_RIBBON, ClientVfxPresets::spawnTestRibbon);
        register(VfxPresetIds.TEST_SLASH, ClientVfxPresets::spawnTestSlash);
        register(VfxPresetIds.TEST_BEAM, ClientVfxPresets::spawnTestBeam);
        register(VfxPresetIds.TEST_SHOCKWAVE, ClientVfxPresets::spawnTestShockwave);
    }

    private ClientVfxPresets() {}

    public static void register(ResourceLocation id, Consumer<VfxSpawnContext> spawner) {
        PRESETS.put(id, spawner);
    }

    public static void spawn(VfxSpawnContext ctx) {
        Consumer<VfxSpawnContext> handler = PRESETS.get(ctx.presetId());
        if (handler != null) {
            handler.accept(ctx);
        }
    }

    private static void spawnCrimsonSlash(VfxSpawnContext ctx) {
        VfxManager vfx = VfxManager.getInstance();
        Vec3 dir = ctx.direction();
        float s = Math.max(0.25f, ctx.scale());

        ColorGradient crimson = ColorGradient.builder()
                .addStop(0.0f, Rgba.of(1.0f, 0.35f, 0.25f, 0.95f))
                .addStop(0.55f, Rgba.of(0.95f, 0.1f, 0.25f, 0.75f))
                .addStop(1.0f, Rgba.of(0.45f, 0.02f, 0.12f, 0.0f))
                .build();

        vfx.spawn(SlashArcEffect.builder(ctx.origin(), dir)
                .rollDegrees(-18.0f)
                .radius(1.35f * s, 3.0f * s)
                .angleDegrees(-115.0f, 115.0f)
                .travelDistance(1.3f * s)
                .duration(9)
                .gradient(crimson)
                .build());

        vfx.spawn(SlashArcEffect.builder(ctx.origin(), dir)
                .rollDegrees(14.0f)
                .radius(1.1f * s, 2.3f * s)
                .angleDegrees(105.0f, -105.0f)
                .travelDistance(1.0f * s)
                .duration(11)
                .gradient(crimson)
                .build());

        // Sweeping ribbon wake following the arc
        VfxMath.OrthonormalBasis basis = VfxMath.buildBasis(dir);
        vfx.spawn(RibbonTrailEffect.builder()
                .emissionTicks(7)
                .pointLifetime(8)
                .width(0.42f * s, 0.02f)
                .gradient(crimson)
                .emitter((trail, tick) -> {
                    double frac = tick / 7.0;
                    double angle = VfxMath.lerp(-1.9, 1.9, frac);
                    Vec3 radial = basis.forward().scale(Math.cos(angle))
                            .add(basis.right().scale(Math.sin(angle)));
                    trail.addPoint(ctx.origin().add(radial.scale(2.4 * s)).add(dir.scale(frac * 0.9 * s)));
                })
                .build());

        // Forward cone spark burst
        vfx.spawn(ParticleEmitterEffect.builder(ctx.origin().add(dir.scale(1.2 * s)))
                .axis(dir)
                .shape(ParticleEmitterEffect.EmissionShape.CONE, 0.35 * s)
                .coneAngleDegrees(55.0)
                .burst((int) (36 * s))
                .speed(0.14 * s, 0.38 * s)
                .physics(0.89f, 0.004f)
                .particleAge(8, 18)
                .size(0.24f * s, 0.01f)
                .gradient(crimson)
                .build());

        vfx.addCameraShake(ctx.origin(), 1.35f * s, 7, 16.0f);
    }

    private static void spawnSolarBeam(VfxSpawnContext ctx) {
        VfxManager vfx = VfxManager.getInstance();
        float s = Math.max(0.25f, ctx.scale());
        Vec3 start = ctx.origin();
        Vec3 end = ctx.target();
        Vec3 dir = ctx.direction();

        ColorGradient solar = ColorGradient.builder()
                .addStop(0.0f, Rgba.of(1.0f, 0.92f, 0.55f, 0.95f))
                .addStop(0.45f, Rgba.of(1.0f, 0.55f, 0.12f, 0.85f))
                .addStop(1.0f, Rgba.of(0.9f, 0.18f, 0.05f, 0.0f))
                .build();

        vfx.spawn(BeamEffect.builder(start, end)
                .radii(0.14f * s, 0.44f * s)
                .duration(18)
                .flareSize(1.35f * s)
                .gradient(solar)
                .build());

        // Directional shockwave ring at muzzle
        vfx.spawn(ShockwaveEffect.builder(start.add(dir.scale(0.5)))
                .normal(dir)
                .shape(ShockwaveEffect.Shape.RING)
                .radius(0.2f * s, 2.2f * s)
                .ringDimensions(0.45f * s, 0.25f * s)
                .duration(12)
                .gradient(solar)
                .build());

        // Impact shockwave & spark explosion at endpoint
        vfx.spawn(ShockwaveEffect.builder(end)
                .normal(new Vec3(0.0, 1.0, 0.0))
                .shape(ShockwaveEffect.Shape.RING)
                .radius(0.3f * s, 3.6f * s)
                .ringDimensions(0.75f * s, 0.55f * s)
                .duration(16)
                .gradient(solar)
                .build());

        vfx.spawn(ParticleEmitterEffect.builder(end)
                .shape(ParticleEmitterEffect.EmissionShape.SPHERE, 0.25 * s)
                .burst((int) (45 * s))
                .speed(0.12 * s, 0.42 * s)
                .physics(0.90f, 0.008f)
                .particleAge(10, 22)
                .size(0.32f * s, 0.02f)
                .gradient(solar)
                .build());

        vfx.addCameraShake(start, 1.6f * s, 12, 22.0f);
        vfx.addCameraShake(end, 2.2f * s, 14, 24.0f);
    }

    private static void spawnVoidNova(VfxSpawnContext ctx) {
        VfxManager vfx = VfxManager.getInstance();
        float s = Math.max(0.25f, ctx.scale());
        Vec3 center = ctx.origin();

        ColorGradient voidColors = ColorGradient.builder()
                .addStop(0.0f, Rgba.of(0.95f, 0.85f, 1.0f, 0.95f))
                .addStop(0.35f, Rgba.of(0.62f, 0.22f, 1.0f, 0.85f))
                .addStop(1.0f, Rgba.of(0.18f, 0.04f, 0.45f, 0.0f))
                .build();

        // Ground ring shockwave
        vfx.spawn(ShockwaveEffect.builder(center.add(0.0, 0.08, 0.0))
                .shape(ShockwaveEffect.Shape.RING)
                .radius(0.5f * s, 6.5f * s)
                .ringDimensions(1.1f * s, 0.85f * s)
                .duration(20)
                .gradient(voidColors)
                .build());

        // Expanding energy dome
        vfx.spawn(ShockwaveEffect.builder(center)
                .shape(ShockwaveEffect.Shape.DOME)
                .radius(0.4f * s, 5.2f * s)
                .duration(18)
                .expansionEasing(Easing.EASE_OUT_EXPO)
                .gradient(voidColors)
                .build());

        // Two orbital ribbons spiraling outward
        for (int arm = 0; arm < 2; arm++) {
            final double phase = arm * Math.PI;
            vfx.spawn(RibbonTrailEffect.builder()
                    .emissionTicks(16)
                    .pointLifetime(10)
                    .width(0.35f * s, 0.02f)
                    .gradient(voidColors)
                    .emitter((trail, tick) -> {
                        double t = tick / 16.0;
                        double angle = phase + t * Math.PI * 3.0;
                        double r = VfxMath.lerp(0.6 * s, 4.5 * s, t);
                        double y = Math.sin(t * Math.PI) * 1.6 * s;
                        trail.addPoint(center.add(Math.cos(angle) * r, y, Math.sin(angle) * r));
                    })
                    .build());
        }

        // Radial particle burst
        vfx.spawn(ParticleEmitterEffect.builder(center.add(0.0, 0.6, 0.0))
                .shape(ParticleEmitterEffect.EmissionShape.RING, 0.8 * s)
                .burst((int) (60 * s))
                .speed(0.18 * s, 0.48 * s)
                .physics(0.91f, -0.002f)
                .particleAge(14, 28)
                .size(0.34f * s, 0.02f)
                .gradient(voidColors)
                .build());

        vfx.addCameraShake(center, 2.8f * s, 16, 26.0f);
    }

    private static void spawnTestParticles(VfxSpawnContext ctx) {
        VfxManager.getInstance().spawn(ParticleEmitterEffect.builder(ctx.origin())
                .shape(ParticleEmitterEffect.EmissionShape.SPHERE, 0.35 * ctx.scale())
                .burst(40)
                .continuous(4, 20)
                .speed(0.08, 0.22)
                .particleAge(14, 26)
                .size(0.28f * ctx.scale(), 0.02f)
                .build());
    }

    private static void spawnTestRibbon(VfxSpawnContext ctx) {
        Vec3 center = ctx.origin();
        float s = Math.max(0.25f, ctx.scale());
        VfxManager.getInstance().spawn(RibbonTrailEffect.builder()
                .emissionTicks(24)
                .pointLifetime(12)
                .width(0.4f * s, 0.03f)
                .emitter((trail, tick) -> {
                    double angle = tick * 0.45;
                    double r = 1.6 * s;
                    trail.addPoint(center.add(Math.cos(angle) * r, 0.4 + tick * 0.07, Math.sin(angle) * r));
                })
                .build());
    }

    private static void spawnTestSlash(VfxSpawnContext ctx) {
        VfxManager.getInstance().spawn(SlashArcEffect.builder(ctx.origin(), ctx.direction())
                .radius(1.2f * ctx.scale(), 2.8f * ctx.scale())
                .duration(12)
                .build());
    }

    private static void spawnTestBeam(VfxSpawnContext ctx) {
        VfxManager.getInstance().spawn(BeamEffect.builder(ctx.origin(), ctx.target())
                .radii(0.12f * ctx.scale(), 0.36f * ctx.scale())
                .duration(22)
                .build());
    }

    private static void spawnTestShockwave(VfxSpawnContext ctx) {
        VfxManager.getInstance().spawn(ShockwaveEffect.builder(ctx.origin())
                .shape(ShockwaveEffect.Shape.RING)
                .radius(0.3f * ctx.scale(), 5.0f * ctx.scale())
                .duration(18)
                .build());
    }
}
