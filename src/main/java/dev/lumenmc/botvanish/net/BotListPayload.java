package dev.lumenmc.botvanish.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** S2C: the current bots (at most {@link BotEntry#MAX_ENTRIES}). Versioned channel id: change the suffix when the format changes. */
public record BotListPayload(List<BotEntry> bots) implements CustomPacketPayload {
    public static final Type<BotListPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenbotvanish", "list_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BotListPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                if (p.bots.size() > BotEntry.MAX_ENTRIES) throw new IllegalArgumentException("too many bots: " + p.bots.size());
                buf.writeVarInt(p.bots.size());
                for (BotEntry e : p.bots) e.write(buf);
            },
            buf -> {
                int n = buf.readVarInt();
                if (n < 0 || n > BotEntry.MAX_ENTRIES) throw new IllegalArgumentException("too many bots: " + n);
                List<BotEntry> out = new ArrayList<>(n);
                for (int i = 0; i < n; i++) out.add(BotEntry.read(buf));
                return new BotListPayload(List.copyOf(out));
            });

    @Override
    public Type<BotListPayload> type() {
        return TYPE;
    }
}
