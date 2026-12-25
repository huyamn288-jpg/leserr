package com.example.orbital;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class OrbitalMod implements ModInitializer {
    // Strike timeline in ticks (20 ticks = 1 second)
    public static final int CHARGE = 60;
    public static final int BEAM_END = 140;
    public static final int LIFETIME = 180;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("orbital", path);
    }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("remote"));
        Item remote = Registry.register(BuiltInRegistries.ITEM, key,
                new RemoteItem(new Item.Properties().setId(key).stacksTo(1)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(tab -> tab.accept(remote));

        PayloadTypeRegistry.clientboundPlay().register(StrikePayload.TYPE, StrikePayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(Strikes::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Strikes.markStale(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Strikes.reset());
    }
}
