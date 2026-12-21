package stellartome;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.common.util.Constants;

/**
 * Reads and writes the books stored in a tome, and turns a tome into one of its books and back. The NBT layout is
 * specified in {@code docs/FORMAT.md}.
 */
public final class TomeData {
    /** Stored books: key to saved item stack. On the tome, and on a turned tome (the other books). */
    public static final String TAG_DATA = "stellartome:data";
    /** Marks a book stack as a tome turned into that book. Ignored on the tome item itself. */
    public static final String TAG_MORPHING = "stellartome:is_morphing";
    /** The key a book is stored under. */
    public static final String TAG_DEFINED_MOD = "stellartome:definedMod";
    /** On a turned tome: the tome item's own other NBT. */
    public static final String TAG_TOME = "stellartome:tome";
    /** On a turned tome: the book's own custom name. */
    public static final String TAG_ORIGINAL_NAME = "stellartome:originalName";

    /** The same layout under the {@code akashictome:} prefix, accepted on a Stellar Tome as input. */
    static final String COMPAT_DATA = "akashictome:data";
    static final String COMPAT_MORPHING = "akashictome:is_morphing";
    private static final String COMPAT_PREFIX = "akashictome:";

    /** Written by the first development builds: a list of stacks, plus flags on turned tomes. */
    static final String LEGACY_BOOKS = "stellartome:books";
    private static final String LEGACY_MORPHED = "stellartome:morphed";
    private static final String LEGACY_SLOT = "stellartome:slot";

    /**
     * Guide items that always fit in the tome even though their names don't look like books. Unlike the config
     * whitelist these also apply to existing config files. The config blacklist still overrides them.
     */
    private static final String[] BUILT_IN_ITEMS = {
            "matteroverdrive:data_pad",
    };

    private TomeData() {
    }

    public static boolean isTome(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemTome;
    }

    /** True for a tome that is currently turned into one of its books. */
    public static boolean isMorphed(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound() || isTome(stack)) {
            return false;
        }
        NBTTagCompound tag = stack.getTagCompound();
        return tag.getBoolean(TAG_MORPHING) || tag.getBoolean(LEGACY_MORPHED);
    }

    // ---- Reading

    /**
     * The books stored in a tome (or the other books of a turned tome), by key, sorted by key. Includes books given
     * in the compatibility layouts.
     */
    public static Map<String, ItemStack> getBookMap(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (stack.isEmpty() || !stack.hasTagCompound()) {
            return books;
        }
        NBTTagCompound tag = stack.getTagCompound();
        readData(tag, TAG_DATA, false, books);
        readData(tag, COMPAT_DATA, true, books);
        NBTTagList legacy = tag.getTagList(LEGACY_BOOKS, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < legacy.tagCount(); i++) {
            ItemStack book = new ItemStack(legacy.getCompoundTagAt(i));
            if (!book.isEmpty()) {
                books.put(uniqueKey(books.keySet(), naturalKey(book)), book);
            }
        }
        return books;
    }

    private static void readData(NBTTagCompound tag, String dataTag, boolean compat, Map<String, ItemStack> into) {
        if (!tag.hasKey(dataTag, Constants.NBT.TAG_COMPOUND)) {
            return;
        }
        NBTTagCompound data = tag.getCompoundTag(dataTag);
        for (String key : data.getKeySet()) {
            if (!data.hasKey(key, Constants.NBT.TAG_COMPOUND)) {
                continue;
            }
            ItemStack book = new ItemStack(data.getCompoundTag(key).copy());
            if (book.isEmpty() || isTome(book) || AkashicCompat.isAkashicTomeItem(book)) {
                continue;
            }
            if (compat) {
                book = AkashicCompat.clean(book);
            }
            into.put(uniqueKey(into.keySet(), key), book);
        }
    }

    /** The stored books, sorted by key. */
    public static List<ItemStack> getBooks(ItemStack stack) {
        return new ArrayList<>(getBookMap(stack).values());
    }

    // ---- Keys

    /** The key a book would like to be stored under (see docs/FORMAT.md, "Keys"). */
    public static String naturalKey(ItemStack book) {
        NBTTagCompound tag = book.getTagCompound();
        if (tag != null && tag.hasKey(TAG_DEFINED_MOD, Constants.NBT.TAG_STRING)
                && !tag.getString(TAG_DEFINED_MOD).isEmpty()) {
            return tag.getString(TAG_DEFINED_MOD);
        }
        String mod = null;
        try {
            mod = book.getItem().getCreatorModId(book);
        } catch (RuntimeException ignored) {
            // fall back to the item id
        }
        if (mod == null || mod.isEmpty()) {
            ResourceLocation id = book.getItem().getRegistryName();
            mod = id != null ? id.getNamespace() : "book";
        }
        return mod.toLowerCase(Locale.ROOT);
    }

    /** {@code base}, or {@code base1}, {@code base2}, ... whichever is not yet used. */
    public static String uniqueKey(Collection<String> used, String base) {
        if (!used.contains(base)) {
            return base;
        }
        for (int i = 1; ; i++) {
            String key = base + i;
            if (!used.contains(key)) {
                return key;
            }
        }
    }

    // ---- Writing

    /** Writes the books to the tome in the tome's own format, dropping every other layout. */
    public static void setBookMap(ItemStack tome, Map<String, ItemStack> books) {
        NBTTagCompound tag = tome.hasTagCompound() ? tome.getTagCompound() : new NBTTagCompound();
        tag.removeTag(COMPAT_DATA);
        tag.removeTag(COMPAT_MORPHING);
        tag.removeTag(LEGACY_BOOKS);
        tag.removeTag(TAG_MORPHING);
        NBTTagCompound data = writeData(books);
        if (data.isEmpty()) {
            tag.removeTag(TAG_DATA);
        } else {
            tag.setTag(TAG_DATA, data);
        }
        tome.setTagCompound(tag.isEmpty() ? null : tag);
    }

    private static NBTTagCompound writeData(Map<String, ItemStack> books) {
        NBTTagCompound data = new NBTTagCompound();
        for (Map.Entry<String, ItemStack> entry : books.entrySet()) {
            ItemStack book = entry.getValue();
            if (book.isEmpty()) {
                continue;
            }
            ItemStack stored = book.copy();
            stored.setCount(1);
            NBTTagCompound bookTag = stored.hasTagCompound() ? stored.getTagCompound() : new NBTTagCompound();
            bookTag.setString(TAG_DEFINED_MOD, entry.getKey());
            stored.setTagCompound(bookTag);
            data.setTag(entry.getKey(), stored.writeToNBT(new NBTTagCompound()));
        }
        return data;
    }

    /** Adds books to the tome, each under its natural key (made unique). */
    public static void addBooks(ItemStack tome, List<ItemStack> added) {
        Map<String, ItemStack> books = getBookMap(tome);
        for (ItemStack book : added) {
            putBook(books, book);
        }
        setBookMap(tome, books);
    }

    /** Puts a book into the map under its natural key (made unique) and returns the key. */
    public static String putBook(Map<String, ItemStack> books, ItemStack book) {
        ItemStack copy = book.copy();
        copy.setCount(1);
        String key = uniqueKey(books.keySet(), naturalKey(copy));
        books.put(key, copy);
        return key;
    }

    /**
     * Moves a tome given in a compatibility layout into the tome's own format. Returns whether anything changed.
     * Done as soon as possible because Akashic Tome, when installed, treats any item carrying
     * {@code akashictome:is_morphing} as one of its own.
     */
    public static boolean normalize(ItemStack tome) {
        if (!isTome(tome) || !tome.hasTagCompound()) {
            return false;
        }
        NBTTagCompound tag = tome.getTagCompound();
        if (!tag.hasKey(COMPAT_DATA) && !tag.hasKey(COMPAT_MORPHING) && !tag.hasKey(LEGACY_BOOKS)
                && !tag.hasKey(TAG_MORPHING)) {
            return false;
        }
        setBookMap(tome, getBookMap(tome));
        return true;
    }

    /** A new tome holding the given books. */
    public static ItemStack createTome(Map<String, ItemStack> books) {
        ItemStack tome = new ItemStack(ModItems.TOME);
        setBookMap(tome, books);
        return tome;
    }

    /** A copy of a book as it should be outside the tome: without any of the tome's tags. */
    public static ItemStack takeOut(ItemStack book) {
        ItemStack copy = book.copy();
        copy.setCount(1);
        NBTTagCompound tag = copy.getTagCompound();
        if (tag != null) {
            tag.removeTag(TAG_DEFINED_MOD);
            if (tag.isEmpty()) {
                copy.setTagCompound(null);
            }
        }
        return copy;
    }

    // ---- Turning into a book and back

    /**
     * Turns the tome into the book stored under {@code key}. Works on a turned tome too (its book goes back first).
     * Returns {@link ItemStack#EMPTY} if there is no such book.
     */
    public static ItemStack morph(ItemStack stack, String key) {
        ItemStack tome = isMorphed(stack) ? revert(stack) : stack;
        if (!isTome(tome)) {
            return ItemStack.EMPTY;
        }
        Map<String, ItemStack> books = getBookMap(tome);
        ItemStack chosen = books.remove(key);
        if (chosen == null || chosen.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack book = chosen.copy();
        book.setCount(1);
        String bookName = book.getDisplayName();
        boolean hadCustomName = book.hasDisplayName();

        // The tome's own other NBT (a custom name, for example) without its books.
        NBTTagCompound tomeTag = tome.hasTagCompound() ? tome.getTagCompound().copy() : new NBTTagCompound();
        tomeTag.removeTag(TAG_DATA);
        tomeTag.removeTag(TAG_MORPHING);
        tomeTag.removeTag(COMPAT_DATA);
        tomeTag.removeTag(COMPAT_MORPHING);
        tomeTag.removeTag(LEGACY_BOOKS);

        NBTTagCompound tag = book.hasTagCompound() ? book.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(TAG_MORPHING, true);
        tag.setString(TAG_DEFINED_MOD, key);
        NBTTagCompound data = writeData(books);
        if (!data.isEmpty()) {
            tag.setTag(TAG_DATA, data);
        }
        if (!tomeTag.isEmpty()) {
            tag.setTag(TAG_TOME, tomeTag);
        }
        if (hadCustomName) {
            tag.setString(TAG_ORIGINAL_NAME, bookName);
        }
        book.setTagCompound(tag);
        book.setStackDisplayName(TextFormatting.RESET + I18n.translateToLocalFormatted(
                "item.stellartome.tome.morphed_name", bookName));
        return book;
    }

    /** Turns a turned tome back into the tome, putting the book back under its key. */
    public static ItemStack revert(ItemStack morphed) {
        if (!isMorphed(morphed)) {
            return morphed;
        }
        Map<String, ItemStack> books = getBookMap(morphed);

        ItemStack book = morphed.copy();
        book.setCount(1);
        NBTTagCompound tag = book.getTagCompound();
        String key = tag.getString(TAG_DEFINED_MOD);
        NBTTagCompound tomeTag = tag.hasKey(TAG_TOME, Constants.NBT.TAG_COMPOUND)
                ? tag.getCompoundTag(TAG_TOME).copy() : null;
        String originalName = tag.hasKey(TAG_ORIGINAL_NAME, Constants.NBT.TAG_STRING)
                ? tag.getString(TAG_ORIGINAL_NAME) : null;
        for (String remove : new String[] {TAG_MORPHING, TAG_DATA, TAG_TOME, TAG_ORIGINAL_NAME, LEGACY_MORPHED,
                LEGACY_SLOT, LEGACY_BOOKS}) {
            tag.removeTag(remove);
        }
        book.clearCustomName();
        if (originalName != null) {
            book.setStackDisplayName(originalName);
        }
        if (book.hasTagCompound() && book.getTagCompound().isEmpty()) {
            book.setTagCompound(null);
        }

        if (key.isEmpty()) {
            putBook(books, book);
        } else {
            books.put(uniqueKey(books.keySet(), key), book);
        }
        ItemStack tome = new ItemStack(ModItems.TOME);
        if (tomeTag != null && !tomeTag.isEmpty()) {
            tome.setTagCompound(tomeTag);
        }
        setBookMap(tome, books);
        return tome;
    }

    // ---- What may go in

    /** Whether a stack may be put into the tome by crafting. */
    public static boolean canStore(ItemStack stack) {
        if (stack.isEmpty() || isTome(stack) || isMorphed(stack) || AkashicCompat.isAkashicStack(stack)) {
            return false;
        }
        Item item = stack.getItem();
        ResourceLocation id = item.getRegistryName();
        if (id == null) {
            return false;
        }
        if (matchesItemList(TomeConfig.blacklistedItems, id, stack.getMetadata())) {
            return false;
        }
        if (TomeConfig.allowAnyItem || matchesItemList(BUILT_IN_ITEMS, id, stack.getMetadata())
                || matchesItemList(TomeConfig.whitelistedItems, id, stack.getMetadata())) {
            return true;
        }
        String namespace = id.getNamespace();
        if ("minecraft".equals(namespace)) {
            return false;
        }
        for (String mod : TomeConfig.blacklistedMods) {
            if (namespace.equalsIgnoreCase(mod.trim())) {
                return false;
            }
        }
        String path = id.getPath().toLowerCase(Locale.ROOT);
        for (String word : TomeConfig.whitelistedNames) {
            String w = word.trim().toLowerCase(Locale.ROOT);
            if (!w.isEmpty() && path.contains(w)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesItemList(String[] entries, ResourceLocation id, int meta) {
        String full = id.toString();
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.equals(full)) {
                return true;
            }
            int lastColon = entry.lastIndexOf(':');
            if (lastColon > 0 && entry.indexOf(':') != lastColon && entry.substring(0, lastColon).equals(full)) {
                try {
                    if (Integer.parseInt(entry.substring(lastColon + 1)) == meta) {
                        return true;
                    }
                } catch (NumberFormatException ignored) {
                    // not a meta suffix
                }
            }
        }
        return false;
    }
}
