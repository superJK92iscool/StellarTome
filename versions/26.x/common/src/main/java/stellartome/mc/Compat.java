package stellartome.mc;

import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Calls that differ between Minecraft versions: 26.x. What differs inside 26.x is in {@code VersionCompat}. */
public final class Compat {
    private Compat() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModernTome.MOD_ID, path);
    }

    /** The creative tab the tome is in. */
    static ResourceKey<CreativeModeTab> toolsTab() {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities"));
    }

    static Component turnedName(Component book) {
        // Minecraft saves a plain name as a string, so use one from the start: the item then equals its saved self.
        String plain = book.getString();
        Object name = book.equals(Component.literal(plain)) ? plain : book;
        return Component.translatable("item.stellartome.tome.morphed_name", name).withStyle(s -> s.withItalic(false));
    }

    /** Puts a book in the player's inventory, or drops it if that is full. */
    static void give(Player player, ItemStack stack) {
        VersionCompat.give(player, stack);
    }

    static void overlay(Player player, Component message) {
        player.sendOverlayMessage(message);
    }

    static Set<String> keys(CompoundTag tag) {
        return new HashSet<>(tag.keySet());
    }

    // ---- Client only

    static void chat(Player player, Component message) {
        player.sendSystemMessage(message);
    }

    static Component link(String text, String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return Component.literal(text).withStyle(ChatFormatting.GRAY);
        }
        return Component.literal(text).withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent.OpenUrl(uri))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(url))));
    }

    static boolean shiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    static boolean hudVisible(Minecraft mc) {
        return VersionCompat.hudVisible(mc);
    }
}
