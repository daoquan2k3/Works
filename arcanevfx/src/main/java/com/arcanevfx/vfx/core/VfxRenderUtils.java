package com.arcanevfx.vfx.core;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.Config;
import com.arcanevfx.vfx.math.ColorGradient.Rgba;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Shared client-side rendering primitives, GL state management, and procedural textures.
 */
public final class VfxRenderUtils {

    private static final ResourceLocation SOFT_GLOW_TEX_ID =
            ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, "dynamic/soft_glow");
    private static boolean glowTextureRegistered = false;

    private VfxRenderUtils() {}

    /**
     * Configures RenderSystem state for custom 3D VFX rendering.
     */
    public static void beginVfxPass(VfxBlendMode blendMode, boolean textured) {
        RenderSystem.enableBlend();
        if (blendMode == VfxBlendMode.ADDITIVE && Config.enableAdditiveGlow) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (textured) {
            ensureGlowTexture();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, SOFT_GLOW_TEX_ID);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }
    }

    /**
     * Restores standard RenderSystem state after a VFX pass.
     */
    public static void endVfxPass() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void emitPosColorVertex(BufferBuilder buffer, Matrix4f pose,
                                          float x, float y, float z, Rgba color) {
        buffer.addVertex(pose, x, y, z)
                .setColor(color.r(), color.g(), color.b(), color.a());
    }

    public static void emitPosTexColorVertex(BufferBuilder buffer, Matrix4f pose,
                                             float x, float y, float z,
                                             float u, float v, Rgba color) {
        buffer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(color.r(), color.g(), color.b(), color.a());
    }

    public static void finishAndDraw(BufferBuilder buffer) {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    /**
     * Emits a double-sided quad (two triangles) in POSITION_COLOR format.
     */
    public static void emitColorQuad(BufferBuilder buffer, Matrix4f pose,
                                     float x0, float y0, float z0, Rgba c0,
                                     float x1, float y1, float z1, Rgba c1,
                                     float x2, float y2, float z2, Rgba c2,
                                     float x3, float y3, float z3, Rgba c3) {
        emitPosColorVertex(buffer, pose, x0, y0, z0, c0);
        emitPosColorVertex(buffer, pose, x1, y1, z1, c1);
        emitPosColorVertex(buffer, pose, x2, y2, z2, c2);

        emitPosColorVertex(buffer, pose, x0, y0, z0, c0);
        emitPosColorVertex(buffer, pose, x2, y2, z2, c2);
        emitPosColorVertex(buffer, pose, x3, y3, z3, c3);
    }

    /**
     * Draws a textured quad using the procedural soft radial glow texture.
     */
    public static void drawSingleGlowQuad(Matrix4f pose,
                                          float x0, float y0, float z0,
                                          float x1, float y1, float z1,
                                          float x2, float y2, float z2,
                                          float x3, float y3, float z3,
                                          Rgba color) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        emitPosTexColorVertex(buffer, pose, x0, y0, z0, 0.0f, 0.0f, color);
        emitPosTexColorVertex(buffer, pose, x1, y1, z1, 1.0f, 0.0f, color);
        emitPosTexColorVertex(buffer, pose, x2, y2, z2, 1.0f, 1.0f, color);

        emitPosTexColorVertex(buffer, pose, x0, y0, z0, 0.0f, 0.0f, color);
        emitPosTexColorVertex(buffer, pose, x2, y2, z2, 1.0f, 1.0f, color);
        emitPosTexColorVertex(buffer, pose, x3, y3, z3, 0.0f, 1.0f, color);
        finishAndDraw(buffer);
    }

    private static void ensureGlowTexture() {
        if (glowTextureRegistered) {
            return;
        }
        int size = 64;
        NativeImage image = new NativeImage(size, size, false);
        double half = (size - 1) * 0.5;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = (px - half) / half;
                double dy = (py - half) / half;
                double dist = Math.sqrt(dx * dx + dy * dy);
                double falloff = Math.max(0.0, 1.0 - dist);
                double intensity = Math.pow(falloff, 2.2);
                int alpha = Math.min(255, Math.max(0, (int) Math.round(intensity * 255.0)));
                // ABGR packed format expected by NativeImage.setPixelRGBA
                int abgr = (alpha << 24) | 0x00FFFFFF;
                image.setPixelRGBA(px, py, abgr);
            }
        }
        DynamicTexture texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(SOFT_GLOW_TEX_ID, texture);
        glowTextureRegistered = true;
    }
}
