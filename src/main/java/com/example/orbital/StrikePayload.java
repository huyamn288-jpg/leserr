package com.example.orbital;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StrikePayload(double x, double y, double z) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StrikePayload> TYPE =
            new CustomPacketPayload.Type<>(OrbitalMod.id("strike"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StrikePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, StrikePayload::x,
            ByteBufCodecs.DOUBLE, StrikePayload::y,
            ByteBufCodecs.DOUBLE, StrikePayload::z,
            StrikePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
