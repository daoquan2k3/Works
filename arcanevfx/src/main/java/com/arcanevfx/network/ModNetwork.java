package com.arcanevfx.network;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.network.packet.CastSkillPacket;
import com.arcanevfx.network.packet.SpawnVfxPacket;
import com.arcanevfx.vfx.VfxSpawnContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/**
 * Forge SimpleChannel networking for server-to-client VFX spawning and client-to-server skill casts.
 */
public final class ModNetwork {

    private static final int PROTOCOL_VERSION = 1;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(ArcaneVfxMod.MOD_ID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    private static int nextPacketId = 0;

    private ModNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(SpawnVfxPacket.class, nextPacketId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SpawnVfxPacket::encode)
                .decoder(SpawnVfxPacket::decode)
                .consumerMainThread(SpawnVfxPacket::handle)
                .add();

        CHANNEL.messageBuilder(CastSkillPacket.class, nextPacketId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CastSkillPacket::encode)
                .decoder(CastSkillPacket::decode)
                .consumerMainThread(CastSkillPacket::handle)
                .add();
    }

    public static void spawnVfxNear(ServerLevel level, VfxSpawnContext context, double radius) {
        Vec3 pos = context.origin();
        CHANNEL.send(
                new SpawnVfxPacket(context),
                PacketDistributor.NEAR.with(new PacketDistributor.TargetPoint(
                        pos.x, pos.y, pos.z, radius, level.dimension()))
        );
    }

    public static void sendToServer(Object packet) {
        CHANNEL.send(packet, PacketDistributor.SERVER.noArg());
    }
}
