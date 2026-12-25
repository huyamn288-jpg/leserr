package com.example.orbital;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class RemoteItem extends Item {
    public RemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            Vec3 from = player.getEyePosition();
            Vec3 to = from.add(player.getViewVector(1.0F).scale(256.0));
            BlockHitResult hit = level.clip(new ClipContext(from, to,
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
            if (hit.getType() == HitResult.Type.MISS || !Strikes.start(serverLevel, hit.getLocation())) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.SUCCESS;
    }
}
