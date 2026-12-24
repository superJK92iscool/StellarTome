package stellartome.mc;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;

/** Forge 1.21.1, client only. */
final class ClientEntry {
    private ClientEntry() {
    }

    static void init() {
        ModernClient client = ModernClient.init(Entry::send, id -> ModList.get().getModContainerById(id)
                .map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> client.tick());
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty event) -> client.leftClickEmpty());
    }
}
