package com.arcanevfx.registry;

import com.arcanevfx.ArcaneVfxMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcaneVfxMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> ARCANE_VFX_TAB = TABS.register("arcanevfx_tab",
            () -> CreativeModeTab.builder()
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .title(Component.translatable("itemGroup.arcanevfx"))
                    .icon(() -> ModItems.ARCANE_CATALYST.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(ModItems.ARCANE_CATALYST.get()))
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
