package com.arcanevfx.client;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.network.ModNetwork;
import com.arcanevfx.network.packet.CastSkillPacket;
import com.arcanevfx.skill.Skill;
import com.arcanevfx.skill.SkillRegistry;
import com.arcanevfx.skill.impl.CrimsonSlashSkill;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client keybindings for casting and cycling skills directly without items.
 */
public final class ModKeybinds {

    public static final String CATEGORY = "key.categories.arcanevfx";

    public static final KeyMapping CAST_SKILL = new KeyMapping(
            "key.arcanevfx.cast_skill",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping CYCLE_SKILL = new KeyMapping(
            "key.arcanevfx.cycle_skill",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    private static ResourceLocation selectedSkillId = CrimsonSlashSkill.ID;

    private ModKeybinds() {}

    @Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(CAST_SKILL);
            event.register(CYCLE_SKILL);
        }
    }

    @Mod.EventBusSubscriber(modid = ArcaneVfxMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBusEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) {
                return;
            }
            while (CYCLE_SKILL.consumeClick()) {
                Skill next = SkillRegistry.getNext(selectedSkillId);
                if (next != null) {
                    selectedSkillId = next.getId();
                    mc.player.displayClientMessage(
                            Component.translatable("message.arcanevfx.selected_skill", next.getDisplayName())
                                    .withStyle(ChatFormatting.AQUA),
                            true
                    );
                }
            }
            while (CAST_SKILL.consumeClick()) {
                ModNetwork.sendToServer(new CastSkillPacket(selectedSkillId));
            }
        }
    }
}
