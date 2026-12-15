package com.arcanevfx.skill;

import com.arcanevfx.ArcaneVfxMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Validates cooldowns and executes skills on the server.
 */
@Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillExecutor {

    private static final SkillCooldownManager COOLDOWNS = new SkillCooldownManager();

    private SkillExecutor() {}

    public static boolean tryCast(ServerPlayer player, ResourceLocation skillId) {
        Optional<Skill> maybeSkill = SkillRegistry.get(skillId);
        if (maybeSkill.isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.arcanevfx.unknown_skill", skillId.toString())
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }

        Skill skill = maybeSkill.get();
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        if (!player.isCreative()) {
            long remaining = COOLDOWNS.getRemainingTicks(player.getUUID(), skill.getId(), now);
            if (remaining > 0) {
                double seconds = remaining / 20.0;
                player.displayClientMessage(
                        Component.translatable("message.arcanevfx.cooldown",
                                        skill.getDisplayName(), String.format("%.1f", seconds))
                                .withStyle(ChatFormatting.YELLOW),
                        true
                );
                return false;
            }
            COOLDOWNS.setCooldown(player.getUUID(), skill.getId(), now, skill.getCooldownTicks());
        }

        skill.execute(level, player);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COOLDOWNS.clearPlayer(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        COOLDOWNS.clearAll();
    }
}
