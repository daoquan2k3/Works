package com.arcanevfx.vfx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Network-serializable descriptor for spawning a VFX preset in world space.
 */
public record VfxSpawnContext(
        ResourceLocation presetId,
        Vec3 origin,
        Vec3 target,
        float scale,
        int colorOverrideArgb
) {
    public VfxSpawnContext(ResourceLocation presetId, Vec3 origin, Vec3 target, float scale) {
        this(presetId, origin, target, scale, 0);
    }

    public Vec3 direction() {
        Vec3 delta = target.subtract(origin);
        return delta.lengthSqr() < 1e-8 ? new Vec3(0.0, 0.0, 1.0) : delta.normalize();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(presetId);
        buf.writeDouble(origin.x);
        buf.writeDouble(origin.y);
        buf.writeDouble(origin.z);
        buf.writeDouble(target.x);
        buf.writeDouble(target.y);
        buf.writeDouble(target.z);
        buf.writeFloat(scale);
        buf.writeInt(colorOverrideArgb);
    }

    public static VfxSpawnContext read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        Vec3 origin = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 target = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        float scale = buf.readFloat();
        int color = buf.readInt();
        return new VfxSpawnContext(id, origin, target, scale, color);
    }
}
