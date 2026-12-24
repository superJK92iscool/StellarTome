package stellartome.mc;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Fabric, both sides. Called by {@code stellartome.boot.FabricBoot}. */
public final class Entry {
    private Entry() {
    }

    public static void init(Object[] args) {
        ModernTome.loadSettings(FabricLoader.getInstance().getConfigDir());
        Contents.register(new Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> void register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<T> value) {
                Registry<T> found = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier());
                Registry.register(found, Compat.id(name), value.get());
            }
        });
        CreativeModeTabEvents.modifyOutputEvent(Compat.toolsTab())
                .register(output -> output.accept(new ItemStack(ModernTome.tome)));
        PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, context) -> payload.handle(context.player()));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> ModernTome.useOnBlock(player, hand,
                hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
        // Fabric has no event for dropping an item, so any item entity that appears is checked.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item) {
                ModernTome.onDropped(item);
            }
        });
    }
}
