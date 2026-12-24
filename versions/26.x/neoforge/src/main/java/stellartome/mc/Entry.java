package stellartome.mc;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge 26.x. Called by {@code stellartome.boot.NeoForgeBoot} with the mod's event bus. */
public final class Entry {
    private Entry() {
    }

    public static void init(Object[] args) {
        IEventBus modBus = (IEventBus) args[0];
        ModernTome.loadSettings(FMLPaths.CONFIGDIR.get());
        ModernTome.creator = stack -> TomeStacks.registries == null ? null
                : stack.getItem().getCreatorModId(TomeStacks.registries, stack);
        modBus.addListener((RegisterEvent event) -> Contents.register(registrar(event)));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(
                ActionPayload.TYPE, ActionPayload.STREAM_CODEC,
                (payload, context) -> payload.handle((ServerPlayer) context.player())));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(Compat.toolsTab())) {
                event.accept(new ItemStack(ModernTome.tome));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (ModernTome.useOnBlock(event.getEntity(), event.getHand(), event.getPos())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemTossEvent event) -> ModernTome.onDropped(event.getEntity()));
        if (FMLEnvironment.getDist().isClient()) {
            ClientEntry.init();
        }
    }

    private static Registrar registrar(RegisterEvent event) {
        return new Registrar() {
            @Override
            public <T> void register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<T> value) {
                event.register(registry, Compat.id(name), value);
            }
        };
    }
}
