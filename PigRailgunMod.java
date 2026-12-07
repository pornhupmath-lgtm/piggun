package com.example.pigrailgun;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class PigRailgunMod implements ModInitializer {
    public static final String MOD_ID = "pigrailgun";
    public static Item PIG_RAILGUN;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "pig_railgun");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        PIG_RAILGUN = Registry.register(BuiltInRegistries.ITEM, key,
                new PigRailgunItem(new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC)));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(PIG_RAILGUN));

        PayloadTypeRegistry.playS2C().register(CutscenePayload.TYPE, CutscenePayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(StrikeManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> StrikeManager.clear());
    }
}
