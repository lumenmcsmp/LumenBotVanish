package dev.lumenmc.botvanish.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** C2S: "send me the bot list". No data: the server is rate limited and decides what to send. */
public record BotRequestPayload() implements CustomPacketPayload {
    public static final Type<BotRequestPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenbotvanish", "request_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BotRequestPayload> CODEC = StreamCodec.of((buf, p) -> {}, buf -> new BotRequestPayload());

    @Override
    public Type<BotRequestPayload> type() {
        return TYPE;
    }
}
