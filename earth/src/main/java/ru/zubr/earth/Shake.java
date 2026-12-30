package ru.zubr.earth;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Тряска камеры у тех, кто рядом. */
public record Shake(float power) implements CustomPacketPayload {
    public static final Type<Shake> TYPE = new Type<>(ZubrEarth.id("shake"));
    public static final StreamCodec<FriendlyByteBuf, Shake> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Shake::power, Shake::new);

    @Override
    public Type<Shake> type() {
        return TYPE;
    }
}
