package stellartome.mc;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.apache.logging.log4j.LogManager;
import stellartome.core.BookRules;
import stellartome.core.SettingsFile;
import stellartome.core.TomeAction;
import stellartome.core.TomeSettings;

/**
 * What the tome does, for Minecraft 1.20.1 and newer. How books are stored on a stack is in {@link TomeStacks} (NBT on
 * 1.20.1, data components later).
 */
public final class ModernTome {
    public static final String MOD_ID = "stellartome";
    public static Item tome;
    /** Where the inventory's armor slots begin, which come between the normal ones and the off hand. */
    private static final int ARMOR_SLOTS = 36;
    private static final int OFF_HAND_SLOT = 40;

    /** The mod that made a stack, where the loader can tell; may return null. */
    public static Function<ItemStack, String> creator = stack -> null;
    /** Client only: opens the book picker for the main or off hand. */
    public static Consumer<Boolean> openScreen = offHand -> { };
    /** Client only: shows guide links for a block (mod id, block name). */
    public static BiConsumer<String, String> showLinks = (mod, block) -> { };

    private ModernTome() {
    }

    /** Reads the settings file in the game's config folder. */
    public static void loadSettings(Path configFolder) {
        try {
            SettingsFile.loadAndSave(configFolder.resolve("stellartome.cfg"));
        } catch (IOException e) {
            LogManager.getLogger("Stellar Tome").warn("Could not read or write the settings file", e);
        }
    }

    // ---- Books

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** The mod a book documents: the one in its book id, else the one that made it, else its item's. */
    static String modOf(ItemStack book) {
        String bookId = TomeStacks.bookId(book);
        if (bookId.indexOf(':') > 0) {
            return BookRules.namespace(bookId);
        }
        String mod = null;
        try {
            mod = creator.apply(book);
        } catch (RuntimeException ignored) {
            // some items can't tell
        }
        return mod == null || mod.isEmpty() ? BookRules.namespace(itemId(book)) : mod;
    }

    static Set<String> modsOf(String key, ItemStack book) {
        return BookRules.modsOf(key, modOf(book), itemId(book));
    }

    /**
     * What makes two books the same book: the item, plus the book id for items that are many different books
     * (Patchouli and others) and the contents for written books.
     */
    static String identity(ItemStack book) {
        String id = itemId(book);
        return id + "#" + (id.startsWith("minecraft:") ? TomeStacks.writing(book) : TomeStacks.bookId(book));
    }

    private static List<String> identities(Iterable<ItemStack> books) {
        List<String> ids = new ArrayList<>();
        books.forEach(book -> ids.add(identity(book)));
        return ids;
    }

    static boolean canStore(ItemStack stack) {
        return isNoTome(stack) && BookRules.canStore(itemId(stack), 0);
    }

    private static boolean isNoTome(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() != tome && !TomeStacks.isTurned(stack)
                && !TomeStacks.isOtherTome(stack);
    }

    /** Whether the add button takes it. Leaves out what is used up or breaks, as the turned tome would go with it. */
    static boolean canAdd(ItemStack stack) {
        return canStore(stack) || isNoTome(stack) && BookRules.canForce(itemId(stack), 0)
                && !(stack.getItem() instanceof BlockItem) && !stack.isDamageableItem() && !TomeStacks.isFood(stack);
    }

    /** What the player carries that can be added to the tome and isn't in it yet, by {@link BookRules#slotKey}. */
    static Map<String, ItemStack> addable(Player player, ItemStack tome) {
        List<String> inside = identities(TomeStacks.books(tome).values());
        Map<String, ItemStack> found = new LinkedHashMap<>();
        for (int slot = 0; slot <= OFF_HAND_SLOT; slot++) {
            if (slot == ARMOR_SLOTS) {
                slot = OFF_HAND_SLOT;
            }
            ItemStack stack = player.getInventory().getItem(slot);
            if (canAdd(stack) && !inside.contains(identity(stack))) {
                found.put(BookRules.slotKey(slot, itemId(stack)), stack);
            }
        }
        return found;
    }

    /** Puts a book into the map under its natural key (made unique). */
    static void put(Map<String, ItemStack> books, String key, ItemStack book) {
        String base = key == null || key.isEmpty() ? modOf(book).toLowerCase(Locale.ROOT) : key;
        books.put(BookRules.uniqueKey(books.keySet(), base), one(book));
    }

    static ItemStack one(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    // ---- Crafting

    /**
     * Tome + books = the tome with those books added. Empty if that isn't what is in the grid, or if a book is
     * already in the tome or in the grid twice.
     */
    static ItemStack attach(List<ItemStack> grid) {
        ItemStack found = ItemStack.EMPTY;
        List<ItemStack> added = new ArrayList<>();
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (TomeStacks.isTome(stack)) {
                if (!found.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                found = stack;
            } else if (canStore(stack)) {
                added.add(one(stack));
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (found.isEmpty() || added.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<String, ItemStack> books = TomeStacks.books(found);
        if (BookRules.anyDuplicate(identities(books.values()), identities(added))) {
            return ItemStack.EMPTY;
        }
        added.forEach(book -> put(books, null, book));
        ItemStack result = one(found);
        TomeStacks.setBooks(result, books);
        return result;
    }

    /**
     * An Akashic or Eccentric Tome alone = a Stellar Tome with its books. With a Stellar Tome next to it, the books are
     * added to that one, unless it already has one of them.
     */
    static ItemStack convert(List<ItemStack> grid) {
        ItemStack other = ItemStack.EMPTY;
        ItemStack found = ItemStack.EMPTY;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (TomeStacks.isOtherTome(stack) && other.isEmpty()) {
                other = stack;
            } else if (TomeStacks.isTome(stack) && found.isEmpty()) {
                found = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (other.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<String, ItemStack> converted = TomeStacks.otherBooks(other);
        ItemStack result = found.isEmpty() ? new ItemStack(tome) : one(found);
        Map<String, ItemStack> books = TomeStacks.books(result);
        if (!found.isEmpty() && BookRules.anyDuplicate(identities(books.values()), identities(converted.values()))) {
            return ItemStack.EMPTY;
        }
        converted.forEach((key, book) -> put(books, key, book));
        TomeStacks.setBooks(result, books);
        return result;
    }

    // ---- Using it

    /** Server side of what the client sends from the book picker and the sneak + left-click. */
    public static void handle(ServerPlayer player, TomeAction action, boolean offHand, String key) {
        // With a container open, the held item may be a backpack or the like whose contents are being changed.
        if (action == null || player == null || player.containerMenu != player.inventoryMenu) {
            return;
        }
        InteractionHand hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack stack = player.getItemInHand(hand);
        switch (action) {
            case MORPH -> {
                ItemStack book = TomeStacks.turnInto(stack, key);
                if (!book.isEmpty()) {
                    player.setItemInHand(hand, book);
                }
            }
            case EXTRACT -> {
                if (TomeStacks.isTome(stack)) {
                    Map<String, ItemStack> books = TomeStacks.books(stack);
                    ItemStack book = books.remove(key);
                    if (book != null) {
                        ItemStack rest = one(stack);
                        TomeStacks.setBooks(rest, books);
                        player.setItemInHand(hand, rest);
                        Compat.give(player, book);
                    }
                }
            }
            case REVERT -> {
                if (TomeStacks.isTurned(stack)) {
                    player.setItemInHand(hand, TomeStacks.revert(stack));
                }
            }
            case ADD -> {
                ItemStack book = TomeStacks.isTome(stack) ? addable(player, stack).get(key) : null;
                if (book != null) {
                    Map<String, ItemStack> books = TomeStacks.books(stack);
                    put(books, null, book);
                    ItemStack result = one(stack);
                    TomeStacks.setBooks(result, books);
                    player.getInventory().removeItem(BookRules.slotOf(key), 1);
                    player.setItemInHand(hand, result);
                }
            }
        }
    }

    /**
     * Sneak + right-click on a block, on both sides: switches to the book for the block's mod, or shows guide links.
     * Returns whether the click was used.
     */
    public static boolean useOnBlock(Player player, InteractionHand hand, BlockPos pos) {
        ItemStack held = player.getItemInHand(hand);
        boolean isTome = TomeStacks.isTome(held);
        if (!TomeSettings.blockLookup || !player.isShiftKeyDown() || player.isSpectator()
                || (!isTome && !TomeStacks.isTurned(held))) {
            return false;
        }
        Block block = player.level().getBlockState(pos).getBlock();
        String rawMod = BuiltInRegistries.BLOCK.getKey(block).getNamespace();
        // Vanilla blocks never switch books (a written book would match them all); they get a wiki link.
        String key = "minecraft".equals(rawMod) ? null : bookFor(held, BookRules.canonical(rawMod));
        if (key == null) {
            // A turned tome is left alone so the book can use the click.
            if (isTome && player.level().isClientSide()) {
                showLinks.accept(rawMod, block.getName().getString());
            }
            return isTome;
        }
        if (!player.level().isClientSide()) {
            Component name = TomeStacks.books(held).get(key).getHoverName();
            ItemStack book = TomeStacks.turnInto(held, key);
            if (!book.isEmpty()) {
                player.setItemInHand(hand, book);
                Compat.overlay(player, Component.translatable("stellartome.message.switched", name));
            }
        }
        return true;
    }

    private static String bookFor(ItemStack held, String mod) {
        if (TomeStacks.isTurned(held) && modsOf(TomeStacks.turnedKey(held), held).contains(mod)) {
            return null;
        }
        return BookRules.findBook(TomeStacks.books(held), mod, ModernTome::modsOf);
    }

    /** Turns a dropped book back into the tome. */
    public static void onDropped(ItemEntity entity) {
        if (TomeSettings.revertOnDrop && TomeStacks.isTurned(entity.getItem())) {
            entity.setItem(TomeStacks.revert(entity.getItem()));
        }
    }

    /** The tome's tooltip lines. */
    static void tooltip(ItemStack stack, boolean shift, Consumer<Component> lines) {
        Map<String, ItemStack> books = TomeStacks.books(stack);
        if (books.isEmpty()) {
            lines.accept(Component.translatable("stellartome.tooltip.empty").withStyle(net.minecraft.ChatFormatting.GRAY));
            return;
        }
        lines.accept(Component.translatable("stellartome.tooltip.count", books.size())
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        if (shift) {
            books.values().forEach(book -> lines.accept(Component.literal(" - ")
                    .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE)
                    .append(Component.empty().withStyle(net.minecraft.ChatFormatting.WHITE)
                            .append(book.getHoverName()))));
        } else {
            lines.accept(Component.translatable("stellartome.tooltip.shift")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    }
}
