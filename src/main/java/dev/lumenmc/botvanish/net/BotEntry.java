package dev.lumenmc.botvanish.net;

import net.minecraft.network.FriendlyByteBuf;

/** One bot in the list. The server sends only what is shown. The owner is not included: Carpet does not record who created a bot. */
public record BotEntry(String name, String dimension, int x, int y, int z) {
    public static final int MAX_ENTRIES = 64;

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name, 32);
        buf.writeUtf(dimension, 64);
        buf.writeVarInt(x);
        buf.writeVarInt(y);
        buf.writeVarInt(z);
    }

    public static BotEntry read(FriendlyByteBuf buf) {
        return new BotEntry(buf.readUtf(32), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
}
