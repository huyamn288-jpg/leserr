package com.example.orbital.client;

import com.example.orbital.OrbitalMod;
import com.example.orbital.StrikePayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.world.phys.Vec3;

public class OrbitalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StrikePayload.TYPE,
                (payload, context) -> Effects.start(new Vec3(payload.x(), payload.y(), payload.z())));
        ClientTickEvents.END_CLIENT_TICK.register(Effects::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(BeamRenderer::render);
        HudElementRegistry.addLast(OrbitalMod.id("flash"), Effects::flash);
    }
}
