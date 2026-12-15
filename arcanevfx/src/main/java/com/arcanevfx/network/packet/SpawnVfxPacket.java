package com.arcanevfx.network.packet;

import com.arcanevfx.vfx.ClientVfxPresets;
import com.arcanevfx.vfx.VfxSpawnContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/**
 * Server -> Client packet instructing nearby clients to spawn a VFX preset.
 */
public final class SpawnVfxPacket {

    private final VfxSpawnContext context;

    public SpawnVfxPacket(VfxSpawnContext context) {
        this.context = context;
    }

    public static void encode(SpawnVfxPacket msg, FriendlyByteBuf buf) {
        msg.context.write(buf);
    }

    public static SpawnVfxPacket decode(FriendlyByteBuf buf) {
        return new SpawnVfxPacket(VfxSpawnContext.read(buf));
    }

    public static void handle(SpawnVfxPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.handle(msg));
        ctx.setPacketHandled(true);
    }

    private static final class ClientHandler {
        private static void handle(SpawnVfxPacket msg) {
            ClientVfxPresets.spawn(msg.context);
        }
    }
}
