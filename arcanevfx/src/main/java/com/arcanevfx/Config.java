package com.arcanevfx;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * Common and client-rendering configuration for ArcaneVFX.
 */
@Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.IntValue MAX_ACTIVE_EFFECTS = BUILDER
            .comment("Maximum number of simultaneous client-side VFX instances.")
            .defineInRange("maxActiveEffects", 256, 16, 4096);

    private static final ForgeConfigSpec.DoubleValue PARTICLE_DENSITY_MULTIPLIER = BUILDER
            .comment("Multiplier applied to burst and continuous particle emission counts.")
            .defineInRange("particleDensityMultiplier", 1.0, 0.1, 4.0);

    private static final ForgeConfigSpec.DoubleValue CAMERA_SHAKE_INTENSITY = BUILDER
            .comment("Global multiplier for camera shake intensity (0 disables shake).")
            .defineInRange("cameraShakeIntensity", 1.0, 0.0, 3.0);

    private static final ForgeConfigSpec.BooleanValue ENABLE_ADDITIVE_GLOW = BUILDER
            .comment("Use additive blending for glowing VFX layers.")
            .define("enableAdditiveGlow", true);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static int maxActiveEffects = 256;
    public static double particleDensityMultiplier = 1.0;
    public static double cameraShakeIntensity = 1.0;
    public static boolean enableAdditiveGlow = true;

    private Config() {}

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        maxActiveEffects = MAX_ACTIVE_EFFECTS.get();
        particleDensityMultiplier = PARTICLE_DENSITY_MULTIPLIER.get();
        cameraShakeIntensity = CAMERA_SHAKE_INTENSITY.get();
        enableAdditiveGlow = ENABLE_ADDITIVE_GLOW.get();
    }
}
