package stellartome.mc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import stellartome.core.TomeAction;

/** What the client asks the server to do with the held tome. */
public record ActionPayload(int action, boolean offHand, String key) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActionPayload> TYPE =
            new CustomPacketPayload.Type<>(Compat.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::action,
            ByteBufCodecs.BOOL, ActionPayload::offHand,
            ByteBufCodecs.STRING_UTF8, ActionPayload::key,
            ActionPayload::new);

    static ActionPayload of(TomeAction action, boolean offHand, String key) {
        return new ActionPayload(action.ordinal(), offHand, key);
    }

    void handle(net.minecraft.server.level.ServerPlayer player) {
        ModernTome.handle(player, TomeAction.byId(action), offHand, key);
    }

    @Override
    public CustomPacketPayload.Type<ActionPayload> type() {
        return TYPE;
    }
}
