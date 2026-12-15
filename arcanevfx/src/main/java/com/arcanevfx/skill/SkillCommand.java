package com.arcanevfx.skill;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.network.ModNetwork;
import com.arcanevfx.vfx.VfxPresetIds;
import com.arcanevfx.vfx.VfxSpawnContext;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.stream.Collectors;

/**
 * In-game test command:
 * - /arcanevfx cast <skillId>
 * - /arcanevfx vfx <presetId> [scale]
 * - /arcanevfx list
 */
@Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillCommand {

    private static final SuggestionProvider<CommandSourceStack> SKILL_SUGGESTIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(
                    SkillRegistry.all().stream().map(Skill::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> VFX_SUGGESTIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(VfxPresetIds.ALL, builder);

    private SkillCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("arcanevfx")
                        .requires(src -> src.hasPermission(0))
                        .then(Commands.literal("cast")
                                .then(Commands.argument("skill", ResourceLocationArgument.id())
                                        .suggests(SKILL_SUGGESTIONS)
                                        .executes(ctx -> executeCast(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "skill")))))
                        .then(Commands.literal("vfx")
                                .then(Commands.argument("preset", ResourceLocationArgument.id())
                                        .suggests(VFX_SUGGESTIONS)
                                        .executes(ctx -> executeVfx(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "preset"),
                                                1.0f))
                                        .then(Commands.argument("scale", FloatArgumentType.floatArg(0.25f, 5.0f))
                                                .executes(ctx -> executeVfx(
                                                        ctx.getSource(),
                                                        ResourceLocationArgument.getId(ctx, "preset"),
                                                        FloatArgumentType.getFloat(ctx, "scale"))))))
                        .then(Commands.literal("list")
                                .executes(ctx -> executeList(ctx.getSource())))
        );
    }

    private static int executeCast(CommandSourceStack source, ResourceLocation skillId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can cast skills with /arcanevfx cast."));
            return 0;
        }
        return SkillExecutor.tryCast(player, skillId) ? Command.SINGLE_SUCCESS : 0;
    }

    private static int executeVfx(CommandSourceStack source, ResourceLocation presetId, float scale) {
        if (!VfxPresetIds.ALL.contains(presetId)) {
            source.sendFailure(Component.literal("Unknown VFX preset: " + presetId));
            return 0;
        }
        Vec3 pos = source.getPosition().add(0.0, 1.2, 0.0);
        Vec3 forward = source.getEntity() != null
                ? source.getEntity().getLookAngle().normalize()
                : new Vec3(0.0, 0.0, 1.0);
        Vec3 origin = pos.add(forward.scale(1.5));
        Vec3 target = origin.add(forward.scale(12.0));
        ModNetwork.spawnVfxNear(source.getLevel(), new VfxSpawnContext(presetId, origin, target, scale), 80.0);
        return Command.SINGLE_SUCCESS;
    }

    private static int executeList(CommandSourceStack source) {
        String skills = SkillRegistry.all().stream()
                .map(s -> s.getId().toString())
                .collect(Collectors.joining(", "));
        String presets = VfxPresetIds.ALL.stream()
                .map(ResourceLocation::toString)
                .collect(Collectors.joining(", "));
        source.sendSuccess(() -> Component.literal("Skills: " + skills), false);
        source.sendSuccess(() -> Component.literal("VFX Presets: " + presets), false);
        return Command.SINGLE_SUCCESS;
    }
}
