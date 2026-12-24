package stellartome.mc;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;
import stellartome.core.TomeAction;

/** Forge 26.x (EventBus 7: every event has its own bus). Called by {@code stellartome.boot.ForgeBoot}. */
public final class Entry {
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(Compat.id("main"))
            .networkProtocolVersion(1).simpleChannel();

    private Entry() {
    }

    public static void init(Object[] args) {
        ModernTome.loadSettings(FMLPaths.CONFIGDIR.get());
        ModernTome.creator = stack -> ((IForgeItem) stack.getItem()).getCreatorModId(stack);
        CHANNEL.messageBuilder(ActionPayload.class, NetworkDirection.PLAY_TO_SERVER)
                .codec(ActionPayload.STREAM_CODEC)
                .consumerMainThread((payload, context) -> payload.handle(context.getSender()))
                .add();
        RegisterEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup())
                .addListener((Consumer<RegisterEvent>) event -> Contents.register(registrar(event)));
        BuildCreativeModeTabContentsEvent.BUS.addListener((Consumer<BuildCreativeModeTabContentsEvent>) event -> {
            if (event.getTabKey().equals(Compat.toolsTab())) {
                event.accept(new ItemStack(ModernTome.tome));
            }
        });
        // Returning true cancels the event.
        PlayerInteractEvent.RightClickBlock.BUS.addListener((Predicate<PlayerInteractEvent.RightClickBlock>) event -> {
            boolean used = ModernTome.useOnBlock(event.getEntity(), event.getHand(), event.getPos());
            if (used) {
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return used;
        });
        ItemTossEvent.BUS.addListener((Consumer<ItemTossEvent>) event -> ModernTome.onDropped(event.getEntity()));
        if (FMLEnvironment.dist.isClient()) {
            ClientEntry.init();
        }
    }

    static void send(TomeAction action, boolean offHand, String key) {
        CHANNEL.send(ActionPayload.of(action, offHand, key), PacketDistributor.SERVER.noArg());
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
