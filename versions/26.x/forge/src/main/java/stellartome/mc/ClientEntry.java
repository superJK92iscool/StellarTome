package stellartome.mc;

import java.util.function.Consumer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;

/** Forge 26.x, client only. */
final class ClientEntry {
    private ClientEntry() {
    }

    static void init() {
        ModernClient client = ModernClient.init(Entry::send, id -> ModList.getModContainerById(id)
                .map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
        TickEvent.ClientTickEvent.Post.BUS.addListener((Consumer<TickEvent.ClientTickEvent.Post>) event -> client.tick());
        PlayerInteractEvent.LeftClickEmpty.BUS.addListener(
                (Consumer<PlayerInteractEvent.LeftClickEmpty>) event -> client.leftClickEmpty());
    }
}
