package com.arcanevfx.vfx.core;

import com.arcanevfx.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Manages decaying camera-shake impulses with distance attenuation.
 */
public final class CameraShakeManager {

    private static final class ShakeImpulse {
        final Vec3 origin;
        final float intensity;
        final float maxRadius;
        final int maxTicks;
        final float phaseOffset;
        int age;

        ShakeImpulse(Vec3 origin, float intensity, int maxTicks, float maxRadius, float phaseOffset) {
            this.origin = origin;
            this.intensity = intensity;
            this.maxTicks = Math.max(1, maxTicks);
            this.maxRadius = Math.max(1.0f, maxRadius);
            this.phaseOffset = phaseOffset;
        }
    }

    private final List<ShakeImpulse> impulses = new ArrayList<>();
    private float timeAccum = 0.0f;

    public void addShake(Vec3 origin, float intensity, int durationTicks, float maxRadius) {
        if (intensity <= 0.0f || durationTicks <= 0) {
            return;
        }
        float phase = (float) (Math.random() * Math.PI * 2.0);
        impulses.add(new ShakeImpulse(origin, intensity, durationTicks, maxRadius, phase));
    }

    public void tick() {
        Iterator<ShakeImpulse> it = impulses.iterator();
        while (it.hasNext()) {
            ShakeImpulse impulse = it.next();
            impulse.age++;
            if (impulse.age >= impulse.maxTicks) {
                it.remove();
            }
        }
    }

    public void clear() {
        impulses.clear();
    }

    public void applyCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (impulses.isEmpty()) {
            return;
        }
        double configScale = Config.cameraShakeIntensity;
        if (configScale <= 0.0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        Vec3 camPos = event.getCamera().getPosition();
        float partialTick = (float) event.getPartialTick();
        timeAccum += 0.25f;

        float totalStrength = 0.0f;
        float weightedPitch = 0.0f;
        float weightedYaw = 0.0f;
        float weightedRoll = 0.0f;

        for (ShakeImpulse impulse : impulses) {
            double dist = camPos.distanceTo(impulse.origin);
            if (dist >= impulse.maxRadius) {
                continue;
            }
            float distFactor = 1.0f - (float) (dist / impulse.maxRadius);
            float lifeFactor = 1.0f - Math.min(1.0f, (impulse.age + partialTick) / (float) impulse.maxTicks);
            float amplitude = impulse.intensity * distFactor * distFactor * lifeFactor * lifeFactor * (float) configScale;

            float t = (impulse.age + partialTick) * 1.85f + impulse.phaseOffset;
            weightedPitch += (float) Math.sin(t * 2.3) * amplitude;
            weightedYaw += (float) Math.cos(t * 1.9 + 1.1) * amplitude * 0.85f;
            weightedRoll += (float) Math.sin(t * 3.1 + 2.4) * amplitude * 1.25f;
            totalStrength += amplitude;
        }

        if (totalStrength > 0.001f) {
            float maxDeg = 8.0f;
            event.setPitch(event.getPitch() + clamp(weightedPitch, -maxDeg, maxDeg));
            event.setYaw(event.getYaw() + clamp(weightedYaw, -maxDeg, maxDeg));
            event.setRoll(event.getRoll() + clamp(weightedRoll, -maxDeg, maxDeg));
        }
    }

    private static float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }
}
