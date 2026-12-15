package com.arcanevfx.vfx.core;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Central client-side lifecycle manager for active VFX instances and camera shake.
 */
@Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VfxManager {

    private static final VfxManager INSTANCE = new VfxManager();

    private final List<VfxInstance> activeEffects = new ArrayList<>();
    private final CameraShakeManager cameraShake = new CameraShakeManager();

    private VfxManager() {}

    public static VfxManager getInstance() {
        return INSTANCE;
    }

    public void spawn(VfxInstance effect) {
        if (effect == null) {
            return;
        }
        int maxActive = Math.max(16, Config.maxActiveEffects);
        if (activeEffects.size() >= maxActive) {
            activeEffects.remove(0);
        }
        activeEffects.add(effect);
    }

    public void addCameraShake(Vec3 origin, float intensity, int durationTicks, float maxRadius) {
        cameraShake.addShake(origin, intensity, durationTicks, maxRadius);
    }

    public int getActiveCount() {
        return activeEffects.size();
    }

    public void clear() {
        activeEffects.clear();
        cameraShake.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        INSTANCE.tickAll();
    }

    @SubscribeEvent
    @SuppressWarnings("removal")
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(event.getPoseStack());
        INSTANCE.renderAll(poseStack, event.getCamera(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        INSTANCE.cameraShake.applyCameraAngles(event);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        INSTANCE.clear();
    }

    private void tickAll() {
        cameraShake.tick();
        Iterator<VfxInstance> it = activeEffects.iterator();
        while (it.hasNext()) {
            VfxInstance effect = it.next();
            effect.tick();
            if (!effect.isAlive()) {
                it.remove();
            }
        }
    }

    private void renderAll(PoseStack poseStack, Camera camera, float partialTick) {
        if (activeEffects.isEmpty()) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        try {
            for (VfxInstance effect : activeEffects) {
                effect.render(poseStack, camera, partialTick);
            }
        } finally {
            poseStack.popPose();
        }
    }
}
