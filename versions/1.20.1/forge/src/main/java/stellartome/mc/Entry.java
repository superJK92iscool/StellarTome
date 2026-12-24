package stellartome.mc;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;
import stellartome.core.TomeAction;

/** Forge 1.20.1. Called by {@code stellartome.boot.ForgeBoot}. */
public final class Entry {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Compat.id("main"), () -> "1", "1"::equals, "1"::equals);

    private Entry() {
    }

    public static void init(Object[] args) {
        ModernTome.loadSettings(FMLPaths.CONFIGDIR.get());
        ModernTome.creator = stack -> stack.getItem().getCreatorModId(stack);
        CHANNEL.registerMessage(0, Action.class, Action::write, Action::read, (action, context) -> {
            context.get().enqueueWork(() -> ModernTome.handle(context.get().getSender(),
                    TomeAction.byId(action.id()), action.offHand(), action.key()));
            context.get().setPacketHandled(true);
        });
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((RegisterEvent event) -> Contents.register(registrar(event)));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(Compat.toolsTab())) {
                event.accept(new ItemStack(ModernTome.tome));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (ModernTome.useOnBlock(event.getEntity(), event.getHand(), event.getPos())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ItemTossEvent event) -> ModernTome.onDropped(event.getEntity()));
        if (FMLEnvironment.dist.isClient()) {
            ClientEntry.init();
        }
    }

    static void send(TomeAction action, boolean offHand, String key) {
        CHANNEL.sendToServer(new Action(action.ordinal(), offHand, key));
    }

    private static Registrar registrar(RegisterEvent event) {
        return new Registrar() {
            @Override
            public <T> void register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<T> value) {
                event.register(registry, Compat.id(name), value);
            }
        };
    }

    /** What the client asks the server to do with the held tome. */
    private record Action(int id, boolean offHand, String key) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(id);
            buffer.writeBoolean(offHand);
            buffer.writeUtf(key);
        }

        static Action read(FriendlyByteBuf buffer) {
            return new Action(buffer.readVarInt(), buffer.readBoolean(), buffer.readUtf());
        }
    }
}
