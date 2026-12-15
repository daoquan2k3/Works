package com.arcanevfx.vfx.core;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;

/**
 * Base class for all client-side active VFX instances managed by {@link VfxManager}.
 */
public abstract class VfxInstance {

    protected int age;
    protected final int maxAge;

    protected VfxInstance(int maxAge) {
        this.maxAge = Math.max(1, maxAge);
    }

    /**
     * Advances simulation by one client tick (20 ticks/second).
     */
    public void tick() {
        age++;
        onTick();
    }

    protected void onTick() {
    }

    /**
     * Renders this effect in world space. The supplied {@link PoseStack} is already
     * translated so (0, 0, 0) corresponds to the current {@link Camera} position.
     */
    public abstract void render(PoseStack poseStack, Camera camera, float partialTick);

    public boolean isAlive() {
        return age < maxAge;
    }

    public int getAge() {
        return age;
    }

    public int getMaxAge() {
        return maxAge;
    }

    /**
     * Normalized lifetime progress in [0, 1].
     */
    public float progress(float partialTick) {
        float t = (age + partialTick) / (float) maxAge;
        if (t < 0.0f) return 0.0f;
        return Math.min(1.0f, t);
    }
}
