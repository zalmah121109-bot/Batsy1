package ru.betsy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScarePayload(int variant) implements CustomPacketPayload {
    public static final Type<ScarePayload> TYPE = new Type<>(Platform.id("scare"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScarePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ScarePayload::variant, ScarePayload::new);

    @Override
    public Type<ScarePayload> type() {
        return TYPE;
    }
}
