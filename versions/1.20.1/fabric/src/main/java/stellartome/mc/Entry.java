package stellartome.mc;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import stellartome.core.TomeAction;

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
                Registry<T> found = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());
                Registry.register(found, Compat.id(name), value.get());
            }
        });
        ItemGroupEvents.modifyEntriesEvent(Compat.toolsTab())
                .register(entries -> entries.accept(new ItemStack(ModernTome.tome)));
        ServerPlayNetworking.registerGlobalReceiver(Compat.id("action"), (server, player, handler, buffer, reply) -> {
            TomeAction action = TomeAction.byId(buffer.readVarInt());
            boolean offHand = buffer.readBoolean();
            String key = buffer.readUtf();
            server.execute(() -> ModernTome.handle(player, action, offHand, key));
        });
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
