package stellartome.mc;

import dev.sixik.unigui.backend.minecraft_impl.HudRender;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

/** Forge 1.20.1, client only. */
final class ClientEntry {
    private ClientEntry() {
    }

    static void init() {
        ModernClient client = ModernClient.init(Entry::send, id -> ModList.get().getModContainerById(id)
                .map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                client.tick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty event) -> client.leftClickEmpty());
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiEvent.Post event) -> {
            // UniGUI's own HUD hook never runs on Forge 1.20.1, so its layers are drawn here, unless another mod
            // already did that this frame.
            if (!client.hudDrawn) {
                HudRender.render(event.getGuiGraphics(), event.getPartialTick());
            }
            client.hudDrawn = false;
        });
    }
}
