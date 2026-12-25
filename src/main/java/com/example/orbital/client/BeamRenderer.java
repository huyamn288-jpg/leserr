package com.example.orbital.client;

import java.util.Random;

import com.example.orbital.OrbitalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** Draws the glowing geometry. All coordinates are relative to the target block. */
final class BeamRenderer {
    private static final float TAU = (float) (Math.PI * 2);

    static void render(LevelRenderContext context) {
        if (Effects.STRIKES.isEmpty()) {
            return;
        }
        PoseStack poseStack = context.poseStack();
        Vec3 camera = context.levelState().cameraRenderState.pos;
        float partial = Effects.partialTick();
        for (Effects.Strike strike : Effects.STRIKES) {
            float t = strike.age + partial;
            poseStack.pushPose();
            poseStack.translate(strike.pos.x - camera.x, strike.pos.y - camera.y, strike.pos.z - camera.z);
            context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
                if (t < OrbitalMod.CHARGE) {
                    charge(pose, buffer, t);
                } else {
                    beam(pose, buffer, t);
                }
            });
            poseStack.popPose();
        }
    }

    private static void charge(PoseStack.Pose pose, VertexConsumer buffer, float t) {
        float p = t / OrbitalMod.CHARGE;
        float flicker = 0.75F + 0.25F * sin(t * 1.9F);

        // red targeting laser
        tube(pose, buffer, 0.05F + 0.15F * p, 0, 300, 0, argb(230 * flicker, 255, 40, 40));
        tube(pose, buffer, 0.2F + 0.5F * p, 0, 300, 0, argb(60 * flicker, 255, 60, 60));

        // shrinking, spinning target rings
        for (int i = 0; i < 3; i++) {
            float radius = (1 - p) * (10 + i * 5) + 3 + i * 2.2F;
            float spin = t * (0.06F + i * 0.02F) * (i % 2 == 0 ? 1 : -1);
            dashedRing(pose, buffer, radius - 0.4F, radius, 0.2F + i * 0.05F, spin, argb(230, 255, 50 + i * 40, 50));
        }

        // energy lines meeting above the target
        for (int i = 0; i < 8; i++) {
            float angle = t * 0.05F + TAU * i / 8;
            float radius = (1 - p) * 14 + 5;
            line(pose, buffer, cos(angle) * radius, 0, sin(angle) * radius, 0, 10 + 50 * p, 0,
                    0.08F + 0.12F * p, argb(200 * p, 80, 200, 255));
        }

        // the weapon charging up in orbit
        for (int i = 0; i < 4; i++) {
            float radius = (3 + i * 4) * (0.4F + p);
            dashedRing(pose, buffer, radius - 0.9F, radius, 110 + i * 3, t * 0.08F * (i % 2 == 0 ? 1 : -1),
                    argb(255 * p, 90, 210, 255));
        }
        dashedRing(pose, buffer, 0, 3 * p, 112, t * 0.3F, argb(255 * p, 220, 250, 255));
    }

    private static void beam(PoseStack.Pose pose, VertexConsumer buffer, float t) {
        float since = t - OrbitalMod.CHARGE;
        float fade = t < OrbitalMod.BEAM_END ? 1.0F
                : Math.max(0.0F, 1.0F - (t - OrbitalMod.BEAM_END) / (OrbitalMod.LIFETIME - OrbitalMod.BEAM_END));
        float width = Math.min(1.0F, since / 5.0F) * fade * (1.0F + 0.08F * sin(t * 2.7F));

        // white core, then cyan, blue and violet glow
        tube(pose, buffer, 1.8F * width, -35, 320, t * 0.2F, argb(255 * fade, 255, 255, 255));
        tube(pose, buffer, 2.6F * width, -35, 320, -t * 0.15F, argb(130 * fade, 140, 235, 255));
        tube(pose, buffer, 4.2F * width, -35, 320, t * 0.1F, argb(55 * fade, 40, 130, 255));
        tube(pose, buffer, 6.5F * width, -35, 320, -t * 0.05F, argb(25 * fade, 130, 50, 255));

        // spinning helixes
        for (int i = 0; i < 3; i++) {
            helix(pose, buffer, 5.5F * width, t * 0.35F + TAU * i / 3, argb(180 * fade, 120, 200, 255));
        }

        // rings racing down the beam
        for (int i = 0; i < 6; i++) {
            float y = 150 - (since * 5 + i * 25) % 150;
            float radius = 5.0F * width + 1.0F + 1.5F * sin(i + t * 0.5F);
            ring(pose, buffer, radius, radius + 1.2F * width, y, argb(150 * fade, 170, 230, 255));
        }

        // ground shockwaves
        for (int i = 0; i < 4; i++) {
            float wave = since - i * 14;
            if (wave <= 0 || wave >= 40) {
                continue;
            }
            float radius = wave * 1.4F + 3;
            float alpha = 1 - wave / 40;
            ring(pose, buffer, radius - 2.5F, radius, 0.4F, argb(180 * alpha, 150, 220, 255));
            tube(pose, buffer, radius, 0, 1 + 4 * alpha, 0, argb(80 * alpha, 120, 190, 255));
        }

        // impact dome
        if (since < 16) {
            float radius = 3 + since * 1.6F;
            int color = argb(110 * (1 - since / 16), 190, 230, 255);
            for (int i = 0; i < 6; i++) {
                float low = TAU / 4 * i / 6;
                float high = TAU / 4 * (i + 1) / 6;
                band(pose, buffer, radius * cos(low), radius * sin(low), radius * cos(high), radius * sin(high), color);
            }
        }

        // flickering electric arcs
        Random random = new Random((long) (t * 0.6F));
        for (int i = 0; i < 10; i++) {
            float angle = random.nextFloat() * TAU;
            float radius = 5 + random.nextFloat() * 10;
            float height = 4 + random.nextFloat() * 18;
            float x = cos(angle) * radius;
            float y = 0;
            float z = sin(angle) * radius;
            for (int step = 1; step <= 6; step++) {
                float left = 1 - step / 6.0F;
                float nx = cos(angle) * radius * left + (random.nextFloat() - 0.5F) * 3 * left;
                float ny = height * step / 6.0F + (random.nextFloat() - 0.5F) * 2;
                float nz = sin(angle) * radius * left + (random.nextFloat() - 0.5F) * 3 * left;
                line(pose, buffer, x, y, z, nx, ny, nz, 0.12F, argb(230 * fade, 200, 240, 255));
                x = nx;
                y = ny;
                z = nz;
            }
        }
    }

    private static void tube(PoseStack.Pose pose, VertexConsumer buffer, float radius,
                             float bottom, float top, float spin, int color) {
        band(pose, buffer, radius, bottom, radius, top, color, spin, 16);
    }

    private static void band(PoseStack.Pose pose, VertexConsumer buffer, float radius0, float y0,
                             float radius1, float y1, int color) {
        band(pose, buffer, radius0, y0, radius1, y1, color, 0, 24);
    }

    private static void band(PoseStack.Pose pose, VertexConsumer buffer, float radius0, float y0,
                             float radius1, float y1, int color, float spin, int sides) {
        for (int i = 0; i < sides; i++) {
            float a = spin + TAU * i / sides;
            float b = spin + TAU * (i + 1) / sides;
            quad(pose, buffer,
                    cos(a) * radius0, y0, sin(a) * radius0,
                    cos(b) * radius0, y0, sin(b) * radius0,
                    cos(b) * radius1, y1, sin(b) * radius1,
                    cos(a) * radius1, y1, sin(a) * radius1, color);
        }
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, float inner, float outer,
                             float y, int color) {
        band(pose, buffer, inner, y, outer, y, color, 0, 40);
    }

    private static void dashedRing(PoseStack.Pose pose, VertexConsumer buffer, float inner, float outer,
                                   float y, float spin, int color) {
        float start = Math.max(0, inner);
        for (int i = 0; i < 40; i++) {
            if (i % 5 == 4) {
                continue;
            }
            float a = spin + TAU * i / 40;
            float b = spin + TAU * (i + 1) / 40;
            quad(pose, buffer,
                    cos(a) * start, y, sin(a) * start,
                    cos(b) * start, y, sin(b) * start,
                    cos(b) * outer, y, sin(b) * outer,
                    cos(a) * outer, y, sin(a) * outer, color);
        }
    }

    private static void helix(PoseStack.Pose pose, VertexConsumer buffer, float radius, float phase, int color) {
        for (int i = 0; i < 70; i++) {
            float y0 = -10 + i * 1.5F;
            float y1 = y0 + 1.5F;
            float a = phase + y0 * 0.15F;
            float b = phase + y1 * 0.15F;
            quad(pose, buffer,
                    cos(a) * radius, y0, sin(a) * radius,
                    cos(b) * radius, y1, sin(b) * radius,
                    cos(b) * radius, y1 + 0.8F, sin(b) * radius,
                    cos(a) * radius, y0 + 0.8F, sin(a) * radius, color);
        }
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer, float x0, float y0, float z0,
                             float x1, float y1, float z1, float w, int color) {
        quad(pose, buffer, x0 - w, y0, z0, x0 + w, y0, z0, x1 + w, y1, z1, x1 - w, y1, z1, color);
        quad(pose, buffer, x0, y0, z0 - w, x0, y0, z0 + w, x1, y1, z1 + w, x1, y1, z1 - w, color);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int color) {
        buffer.addVertex(pose, ax, ay, az).setColor(color);
        buffer.addVertex(pose, bx, by, bz).setColor(color);
        buffer.addVertex(pose, cx, cy, cz).setColor(color);
        buffer.addVertex(pose, dx, dy, dz).setColor(color);
        // reversed copy so the face shows from both sides
        buffer.addVertex(pose, dx, dy, dz).setColor(color);
        buffer.addVertex(pose, cx, cy, cz).setColor(color);
        buffer.addVertex(pose, bx, by, bz).setColor(color);
        buffer.addVertex(pose, ax, ay, az).setColor(color);
    }

    private static int argb(float alpha, int red, int green, int blue) {
        int a = Math.max(0, Math.min(255, (int) alpha));
        return (a << 24) | (red << 16) | (green << 8) | blue;
    }

    private static float sin(float value) {
        return (float) Math.sin(value);
    }

    private static float cos(float value) {
        return (float) Math.cos(value);
    }
}
