package com.arcanevfx.network.packet;

import com.arcanevfx.skill.SkillExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> Server packet requesting execution of a registered skill.
 */
public final class CastSkillPacket {

    private final ResourceLocation skillId;

    public CastSkillPacket(ResourceLocation skillId) {
        this.skillId = skillId;
    }

    public static void encode(CastSkillPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.skillId);
    }

    public static CastSkillPacket decode(FriendlyByteBuf buf) {
        return new CastSkillPacket(buf.readResourceLocation());
    }

    public static void handle(CastSkillPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            SkillExecutor.tryCast(sender, msg.skillId);
        }
        ctx.setPacketHandled(true);
    }
}
