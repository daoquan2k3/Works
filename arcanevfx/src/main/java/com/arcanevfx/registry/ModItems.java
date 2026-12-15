package com.arcanevfx.registry;

import com.arcanevfx.ArcaneVfxMod;
import com.arcanevfx.item.ArcaneCatalystItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ArcaneVfxMod.MOD_ID);

    public static final RegistryObject<Item> ARCANE_CATALYST = ITEMS.register("arcane_catalyst",
            () -> new ArcaneCatalystItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private ModItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
