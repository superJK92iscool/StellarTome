package stellartome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.common.util.Constants;

/**
 * Reads and writes the books stored in a tome, and turns a tome into one of its books and back.
 *
 * <p>An unmorphed tome is an {@link ItemTome} with the list of books in {@link #TAG_BOOKS}. A morphed tome is the
 * selected book itself, carrying {@link #TAG_MORPHED}, the remaining books and the slot it came from.
 */
public final class TomeData {
    public static final String TAG_BOOKS = "stellartome:books";
    public static final String TAG_MORPHED = "stellartome:morphed";
    public static final String TAG_SLOT = "stellartome:slot";
    public static final String TAG_ORIGINAL_NAME = "stellartome:originalName";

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
        return !stack.isEmpty() && stack.hasTagCompound() && stack.getTagCompound().getBoolean(TAG_MORPHED);
    }

    /** The books stored in an unmorphed tome (or the remaining books of a morphed one). */
    public static List<ItemStack> getBooks(ItemStack stack) {
        List<ItemStack> books = new ArrayList<>();
        if (stack.isEmpty() || !stack.hasTagCompound()) {
            return books;
        }
        NBTTagList list = stack.getTagCompound().getTagList(TAG_BOOKS, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack book = new ItemStack(list.getCompoundTagAt(i));
            if (!book.isEmpty()) {
                books.add(book);
            }
        }
        return books;
    }

    public static NBTTagList writeBooks(List<ItemStack> books) {
        NBTTagList list = new NBTTagList();
        for (ItemStack book : books) {
            if (!book.isEmpty()) {
                list.appendTag(book.writeToNBT(new NBTTagCompound()));
            }
        }
        return list;
    }

    public static void setBooks(ItemStack tome, List<ItemStack> books) {
        NBTTagCompound tag = tome.hasTagCompound() ? tome.getTagCompound() : new NBTTagCompound();
        if (books.isEmpty()) {
            tag.removeTag(TAG_BOOKS);
        } else {
            tag.setTag(TAG_BOOKS, writeBooks(books));
        }
        tome.setTagCompound(tag.isEmpty() ? null : tag);
    }

    /** A new, unmorphed tome holding the given books. */
    public static ItemStack createTome(List<ItemStack> books) {
        ItemStack tome = new ItemStack(ModItems.TOME);
        setBooks(tome, books);
        return tome;
    }

    /**
     * Turns the tome into the book at {@code index}. Works on an unmorphed tome and on a morphed one (the book it
     * currently is goes back first). Returns {@link ItemStack#EMPTY} if the index is invalid.
     */
    public static ItemStack morph(ItemStack stack, int index) {
        ItemStack tome = isMorphed(stack) ? revert(stack) : stack;
        if (!isTome(tome)) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> books = getBooks(tome);
        if (index < 0 || index >= books.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack book = books.remove(index).copy();
        book.setCount(1);
        String bookName = book.getDisplayName();

        NBTTagCompound tag = book.hasTagCompound() ? book.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(TAG_MORPHED, true);
        tag.setInteger(TAG_SLOT, index);
        tag.setTag(TAG_BOOKS, writeBooks(books));
        if (book.hasDisplayName()) {
            tag.setString(TAG_ORIGINAL_NAME, bookName);
        }
        book.setTagCompound(tag);
        book.setStackDisplayName(TextFormatting.RESET + I18n.translateToLocalFormatted(
                "item.stellartome.tome.morphed_name", bookName));
        return book;
    }

    /** Turns a morphed tome back into the tome, putting the book back in the slot it came from. */
    public static ItemStack revert(ItemStack morphed) {
        if (!isMorphed(morphed)) {
            return morphed;
        }
        NBTTagCompound tag = morphed.getTagCompound();
        List<ItemStack> books = getBooks(morphed);
        int slot = tag.getInteger(TAG_SLOT);

        ItemStack book = morphed.copy();
        book.setCount(1);
        NBTTagCompound bookTag = book.getTagCompound();
        bookTag.removeTag(TAG_MORPHED);
        bookTag.removeTag(TAG_SLOT);
        bookTag.removeTag(TAG_BOOKS);
        String originalName = bookTag.hasKey(TAG_ORIGINAL_NAME, Constants.NBT.TAG_STRING)
                ? bookTag.getString(TAG_ORIGINAL_NAME) : null;
        bookTag.removeTag(TAG_ORIGINAL_NAME);
        book.clearCustomName();
        if (originalName != null) {
            book.setStackDisplayName(originalName);
        }
        if (book.hasTagCompound() && book.getTagCompound().isEmpty()) {
            book.setTagCompound(null);
        }

        books.add(Math.max(0, Math.min(slot, books.size())), book);
        return createTome(books);
    }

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
