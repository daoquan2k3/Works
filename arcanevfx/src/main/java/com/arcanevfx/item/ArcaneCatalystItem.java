package com.arcanevfx.item;

import com.arcanevfx.skill.Skill;
import com.arcanevfx.skill.SkillExecutor;
import com.arcanevfx.skill.SkillRegistry;
import com.arcanevfx.skill.impl.CrimsonSlashSkill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Debug / gameplay catalyst item:
 * - Right-click: cast bound skill
 * - Sneak + Right-click: cycle bound skill
 */
public class ArcaneCatalystItem extends Item {

    private static final String TAG_SKILL = "BoundSkill";

    public ArcaneCatalystItem(Properties properties) {
        super(properties);
    }

    public static ResourceLocation getBoundSkillId(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains(TAG_SKILL)) {
                ResourceLocation parsed = ResourceLocation.tryParse(tag.getString(TAG_SKILL));
                if (parsed != null && SkillRegistry.get(parsed).isPresent()) {
                    return parsed;
                }
            }
        }
        return CrimsonSlashSkill.ID;
    }

    public static void setBoundSkillId(ItemStack stack, ResourceLocation id) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(TAG_SKILL, id.toString()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                Skill next = SkillRegistry.getNext(getBoundSkillId(stack));
                if (next != null) {
                    setBoundSkillId(stack, next.getId());
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.arcanevfx.selected_skill", next.getDisplayName())
                                    .withStyle(ChatFormatting.AQUA),
                            true
                    );
                }
            } else {
                SkillExecutor.tryCast(serverPlayer, getBoundSkillId(stack));
            }
        }

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation id = getBoundSkillId(stack);
        Component name = SkillRegistry.get(id)
                .map(Skill::getDisplayName)
                .orElse(Component.literal(id.toString()));
        tooltip.add(Component.translatable("tooltip.arcanevfx.catalyst.bound", name).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.arcanevfx.catalyst.usage").withStyle(ChatFormatting.GRAY));
    }
}
