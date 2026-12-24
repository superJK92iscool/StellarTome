package stellartome.mc;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.HitResult;

/** Fabric, client only. Called by {@code stellartome.boot.FabricClientBoot}. */
public final class ClientEntry {
    private ClientEntry() {
    }

    public static void init(Object[] args) {
        ModernClient client = ModernClient.init((action, offHand, key) -> {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            buffer.writeVarInt(action.ordinal());
            buffer.writeBoolean(offHand);
            buffer.writeUtf(key);
            ClientPlayNetworking.send(Compat.id("action"), buffer);
        }, ClientEntry::modName);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> client.tick());
        ClientPreAttackCallback.EVENT.register((minecraft, player, clicks) -> {
            if (clicks != 0 && minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.MISS) {
                client.leftClickEmpty();
            }
            return false;
        });
    }

    private static String modName(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(mod -> mod.getMetadata().getName()).orElse(null);
    }
}
