package com.arcanevfx;

import com.arcanevfx.network.ModNetwork;
import com.arcanevfx.registry.ModCreativeTabs;
import com.arcanevfx.registry.ModItems;
import com.arcanevfx.skill.SkillRegistry;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Main entry point for the ArcaneVFX mod.
 */
@Mod(ArcaneVfxMod.MOD_ID)
public class ArcaneVfxMod {

    public static final String MOD_ID = "arcanevfx";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ArcaneVfxMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);

        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        SkillRegistry.registerDefaults();

        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("ArcaneVFX initialized with {} default skills.", SkillRegistry.all().size());
    }
}
