package com.example.orbital.mixin;

import com.example.orbital.client.Effects;

import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow @Final private Quaternionf rotation;

    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "update", at = @At("TAIL"), require = 0)
    private void orbital$shake(CallbackInfo ci) {
        float power = Effects.shake();
        if (power <= 0.01F) {
            return;
        }
        double time = (System.nanoTime() % 100_000_000_000L) / 1.0e9;
        float yaw = (float) (Math.sin(time * 53) + Math.sin(time * 31 + 2)) * 0.5F * power;
        float pitch = (float) (Math.sin(time * 47 + 4) + Math.sin(time * 29 + 1)) * 0.5F * power;
        float roll = (float) Math.sin(time * 41 + 3) * power * 0.6F;
        setRotation(yRot + yaw, xRot + pitch);
        rotation.rotateZ((float) Math.toRadians(roll));
    }
}
