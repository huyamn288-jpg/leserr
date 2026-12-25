package com.example.orbital.client;

import java.util.ArrayList;
import java.util.List;

import com.example.orbital.OrbitalMod;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

/** Client side state: camera shake strength and the white flash. */
public final class Effects {
    static final float SHAKE = 1.0F; // 0 = no camera shake, 2 = double
    static final List<Strike> STRIKES = new ArrayList<>();

    static final class Strike {
        final Vec3 pos;
        int age;

        Strike(Vec3 pos) {
            this.pos = pos;
        }
    }

    static void start(Vec3 pos) {
        STRIKES.add(new Strike(pos));
    }

    static void tick(Minecraft client) {
        if (client.level == null) {
            STRIKES.clear();
        } else if (!client.isPaused()) {
            STRIKES.removeIf(strike -> ++strike.age >= OrbitalMod.LIFETIME);
        }
    }

    static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    private static float nearness(Strike strike) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return 0.0F;
        }
        return (float) Math.max(0.0, 1.0 - client.player.position().distanceTo(strike.pos) / 180.0);
    }

    /** Camera shake in degrees. */
    public static float shake() {
        float strength = 0.0F;
        for (Strike strike : STRIKES) {
            float t = strike.age + partialTick();
            float power;
            if (t < OrbitalMod.CHARGE) {
                power = 0.8F * t / OrbitalMod.CHARGE;
            } else if (t < OrbitalMod.BEAM_END) {
                float hit = Math.max(0.0F, 1.0F - (t - OrbitalMod.CHARGE) / 20.0F);
                power = 2.8F + 4.0F * hit;
            } else {
                power = 2.8F * Math.max(0.0F,
                        1.0F - (t - OrbitalMod.BEAM_END) / (OrbitalMod.LIFETIME - OrbitalMod.BEAM_END));
            }
            strength = Math.max(strength, power * nearness(strike));
        }
        return strength * SHAKE;
    }

    static void flash(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        float alpha = 0.0F;
        for (Strike strike : STRIKES) {
            float since = strike.age + partialTick() - OrbitalMod.CHARGE;
            if (since >= 0.0F && since < 16.0F) {
                alpha = Math.max(alpha, 0.9F * (1.0F - since / 16.0F) * nearness(strike));
            }
        }
        if (alpha > 0.01F) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ((int) (alpha * 255) << 24) | 0xE8F8FF);
        }
    }
}
