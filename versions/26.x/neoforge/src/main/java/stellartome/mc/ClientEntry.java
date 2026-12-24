package stellartome.mc;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** NeoForge 26.x, client only. */
final class ClientEntry {
    private ClientEntry() {
    }

    static void init() {
        ModernClient client = ModernClient.init((action, offHand, key) ->
                ClientPacketDistributor.sendToServer(ActionPayload.of(action, offHand, key)),
                id -> ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client.tick());
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty event) -> client.leftClickEmpty());
    }
}
