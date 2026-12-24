package stellartome.mc;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** NeoForge 1.21.1, client only. */
final class ClientEntry {
    private ClientEntry() {
    }

    static void init() {
        ModernClient client = ModernClient.init((action, offHand, key) ->
                PacketDistributor.sendToServer(ActionPayload.of(action, offHand, key)),
                id -> ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client.tick());
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty event) -> client.leftClickEmpty());
    }
}
