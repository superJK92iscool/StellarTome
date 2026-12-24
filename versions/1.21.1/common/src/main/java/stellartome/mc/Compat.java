package stellartome.mc;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Calls that differ between Minecraft versions: 1.21.1. */
public final class Compat {
    private Compat() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModernTome.MOD_ID, path);
    }

    /** The creative tab the tome is in. */
    static ResourceKey<CreativeModeTab> toolsTab() {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("tools_and_utilities"));
    }

    static Component turnedName(Component book) {
        // Minecraft saves a plain name as a string, so use one from the start: the item then equals its saved self.
        String plain = book.getString();
        Object name = book.equals(Component.literal(plain)) ? plain : book;
        return Component.translatable("item.stellartome.tome.morphed_name", name).withStyle(s -> s.withItalic(false));
    }

    /** Puts a book in the player's inventory, or drops it if that is full. */
    static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }

    static void overlay(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    static java.util.Set<String> keys(net.minecraft.nbt.CompoundTag tag) {
        return new java.util.HashSet<>(tag.getAllKeys());
    }

    // ---- Client only

    static void chat(Player player, Component message) {
        player.displayClientMessage(message, false);
    }

    static Component link(String text, String url) {
        return Component.literal(text).withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(url))));
    }

    static boolean shiftDown() {
        return Screen.hasShiftDown();
    }

    static boolean hudVisible(Minecraft mc) {
        return mc.screen == null && !mc.options.hideGui;
    }
}
