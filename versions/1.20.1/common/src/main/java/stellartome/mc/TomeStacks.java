package stellartome.mc;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import stellartome.core.BookRules;

/** Books stored in NBT, in the layout of {@code docs/FORMAT.md}: Minecraft 1.20.1. */
public final class TomeStacks {
    private static final String DATA = "stellartome:data";
    private static final String MORPHING = "stellartome:is_morphing";
    private static final String DEFINED_MOD = "stellartome:definedMod";
    private static final String TOME = "stellartome:tome";
    private static final String ORIGINAL_NAME = "stellartome:originalName";

    private static final String AKASHIC = "akashictome:";
    private static final String AKASHIC_TOME = "akashictome:tome";
    private static final String AKASHIC_DATA = "akashictome:data";
    private static final String AKASHIC_MORPHING = "akashictome:is_morphing";
    private static final String AKASHIC_DEFINED_MOD = "akashictome:definedMod";

    /** Where items that are many different books keep which one they are. */
    private static final String[] BOOK_ID_TAGS = {
            "patchouli:book", "modonomicon:book_id", "guideId", "guide",
    };

    private TomeStacks() {
    }

    /** A tome that isn't turned into a book. */
    static boolean isTome(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModernTome.tome;
    }

    static boolean isTurned(ItemStack stack) {
        return !stack.isEmpty() && !isTome(stack) && stack.hasTag() && stack.getTag().getBoolean(MORPHING);
    }

    static String turnedKey(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString(DEFINED_MOD) : "";
    }

    // ---- Books in a tome

    static Map<String, ItemStack> books(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (stack.hasTag()) {
            read(stack.getTag(), DATA, books);
            // The same layout under Akashic Tome's prefix, from pack scripts.
            read(stack.getTag(), AKASHIC_DATA, books);
        }
        return books;
    }

    private static void read(CompoundTag tag, String name, Map<String, ItemStack> into) {
        CompoundTag data = tag.getCompound(name);
        for (String key : data.getAllKeys()) {
            if (!data.contains(key, Tag.TAG_COMPOUND)) {
                continue;
            }
            ItemStack book = ItemStack.of(data.getCompound(key));
            if (!book.isEmpty() && !isTome(book) && !ModernTome.itemId(book).equals(AKASHIC_TOME)) {
                into.put(BookRules.uniqueKey(into.keySet(), key), clean(book));
            }
        }
    }

    static void setBooks(ItemStack stack, Map<String, ItemStack> books) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.remove(AKASHIC_DATA);
        tag.remove(AKASHIC_MORPHING);
        CompoundTag data = new CompoundTag();
        books.forEach((key, book) -> {
            ItemStack stored = ModernTome.one(book);
            stored.getOrCreateTag().putString(DEFINED_MOD, key);
            data.put(key, stored.save(new CompoundTag()));
        });
        if (data.isEmpty()) {
            tag.remove(DATA);
        } else {
            tag.put(DATA, data);
        }
        dropEmptyTag(stack);
    }

    /** Moves books given under Akashic Tome's prefix into the tome's own tags. */
    static void normalize(ItemStack stack) {
        if (stack.hasTag() && (stack.getTag().contains(AKASHIC_DATA) || stack.getTag().contains(AKASHIC_MORPHING))) {
            setBooks(stack, books(stack));
        }
    }

    // ---- Turning into a book and back

    static ItemStack turnInto(ItemStack stack, String key) {
        ItemStack tome = isTurned(stack) ? revert(stack) : stack;
        if (!isTome(tome)) {
            return ItemStack.EMPTY;
        }
        Map<String, ItemStack> books = books(tome);
        ItemStack book = books.remove(key);
        if (book == null) {
            return ItemStack.EMPTY;
        }
        Component name = book.getHoverName();
        boolean renamed = book.hasCustomHoverName();
        setBooks(book, books);
        CompoundTag tag = book.getOrCreateTag();
        tag.putBoolean(MORPHING, true);
        tag.putString(DEFINED_MOD, key);
        ItemStack bare = ModernTome.one(tome);
        setBooks(bare, Map.of());
        if (bare.hasTag()) {
            tag.put(TOME, bare.getTag());
        }
        if (renamed) {
            tag.putString(ORIGINAL_NAME, Component.Serializer.toJson(name));
        }
        book.setHoverName(Compat.turnedName(name));
        return book;
    }

    static ItemStack revert(ItemStack turned) {
        if (!isTurned(turned)) {
            return turned;
        }
        Map<String, ItemStack> books = books(turned);
        CompoundTag tag = turned.getTag();
        ItemStack book = ModernTome.one(turned);
        CompoundTag bookTag = book.getTag();
        for (String remove : new String[] {DATA, MORPHING, DEFINED_MOD, TOME, ORIGINAL_NAME}) {
            bookTag.remove(remove);
        }
        book.resetHoverName();
        if (tag.contains(ORIGINAL_NAME)) {
            MutableComponent name = Component.Serializer.fromJson(tag.getString(ORIGINAL_NAME));
            book.setHoverName(name);
        }
        dropEmptyTag(book);
        ModernTome.put(books, tag.getString(DEFINED_MOD), book);
        ItemStack tome = new ItemStack(ModernTome.tome);
        if (tag.contains(TOME, Tag.TAG_COMPOUND)) {
            tome.setTag(tag.getCompound(TOME).copy());
        }
        setBooks(tome, books);
        return tome;
    }

    // ---- Telling books apart

    static String bookId(ItemStack stack) {
        if (stack.hasTag()) {
            for (String name : BOOK_ID_TAGS) {
                if (stack.getTag().contains(name, Tag.TAG_STRING)) {
                    return stack.getTag().getString(name);
                }
            }
        }
        return "";
    }

    /** Title and author of a written book, or the pages of a book and quill. */
    static String writing(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.contains("title") ? tag.getString("title") + "\0" + tag.getString("author")
                : tag.getList("pages", Tag.TAG_STRING).toString();
    }

    // ---- Akashic Tome

    static boolean isAkashic(ItemStack stack) {
        return !stack.isEmpty() && !isTome(stack) && (ModernTome.itemId(stack).equals(AKASHIC_TOME)
                || stack.hasTag() && stack.getTag().getBoolean(AKASHIC_MORPHING));
    }

    /** All books of an Akashic Tome, including the one it is currently turned into. */
    static Map<String, ItemStack> akashicBooks(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (stack.hasTag()) {
            read(stack.getTag(), AKASHIC_DATA, books);
        }
        if (!ModernTome.itemId(stack).equals(AKASHIC_TOME)) {
            ModernTome.put(books, stack.getTag().getString(AKASHIC_DEFINED_MOD), clean(stack));
        }
        return books;
    }

    /** A single book without any tags of either tome, or the name a turned Akashic Tome gave it. */
    private static ItemStack clean(ItemStack stack) {
        ItemStack copy = ModernTome.one(stack);
        CompoundTag tag = copy.getTag();
        if (tag == null) {
            return copy;
        }
        if (tag.getBoolean(AKASHIC_MORPHING)) {
            copy.resetHoverName();
        }
        for (String name : new ArrayList<>(tag.getAllKeys())) {
            if (name.startsWith(AKASHIC) || name.equals(DEFINED_MOD)) {
                tag.remove(name);
            }
        }
        dropEmptyTag(copy);
        return copy;
    }

    private static void dropEmptyTag(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().isEmpty()) {
            stack.setTag(null);
        }
    }
}
