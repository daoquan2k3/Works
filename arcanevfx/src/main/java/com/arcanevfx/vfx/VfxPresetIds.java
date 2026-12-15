package com.arcanevfx.vfx;

import com.arcanevfx.ArcaneVfxMod;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Shared VFX preset identifiers usable from both server and client.
 */
public final class VfxPresetIds {

    public static final ResourceLocation CRIMSON_SLASH = id("crimson_slash");
    public static final ResourceLocation SOLAR_BEAM = id("solar_beam");
    public static final ResourceLocation VOID_NOVA = id("void_nova");

    public static final ResourceLocation TEST_PARTICLES = id("test_particles");
    public static final ResourceLocation TEST_RIBBON = id("test_ribbon");
    public static final ResourceLocation TEST_SLASH = id("test_slash");
    public static final ResourceLocation TEST_BEAM = id("test_beam");
    public static final ResourceLocation TEST_SHOCKWAVE = id("test_shockwave");

    public static final List<ResourceLocation> ALL = List.of(
            CRIMSON_SLASH,
            SOLAR_BEAM,
            VOID_NOVA,
            TEST_PARTICLES,
            TEST_RIBBON,
            TEST_SLASH,
            TEST_BEAM,
            TEST_SHOCKWAVE
    );

    private VfxPresetIds() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, path);
    }
}
