package stellartome;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/**
 * Reads the books out of an Akashic Tome (1.12.2) so it can be converted into a Stellar Tome.
 *
 * <p>Akashic Tome keeps its books in the {@code akashictome:data} compound, one entry per mod id, each entry being a
 * saved item stack. A tome turned into a book is that book carrying {@code akashictome:is_morphing}, the other books
 * in {@code akashictome:data} and a custom name it set ({@code akashictome:displayName}). Morphed tomes are plain
 * items of other mods, so they can be converted even without Akashic Tome installed.
 */
public final class AkashicCompat {
    public static final ResourceLocation TOME_ID = new ResourceLocation("akashictome", "tome");
    private static final String PREFIX = "akashictome:";
    private static final String TAG_DATA = "akashictome:data";
    private static final String TAG_MORPHING = "akashictome:is_morphing";
    private static final String TAG_DISPLAY_NAME = "akashictome:displayName";

    private AkashicCompat() {
    }

    public static boolean isAkashicTomeItem(ItemStack stack) {
        return !stack.isEmpty() && TOME_ID.equals(stack.getItem().getRegistryName());
    }

    /** An Akashic Tome, either as the tome item or turned into one of its books. */
    public static boolean isAkashicStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (isAkashicTomeItem(stack)) {
            return true;
        }
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.getBoolean(TAG_MORPHING);
    }

    /** All books held by an Akashic Tome stack, including the book a morphed tome currently is. */
    public static List<ItemStack> extractBooks(ItemStack stack) {
        List<ItemStack> books = new ArrayList<>();
        if (!isAkashicStack(stack)) {
            return books;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (!isAkashicTomeItem(stack)) {
            // Morphed: the stack itself is one of the books.
            ItemStack current = clean(stack);
            if (!current.isEmpty()) {
                books.add(current);
            }
        }
        if (tag != null && tag.hasKey(TAG_DATA, 10)) {
            NBTTagCompound data = tag.getCompoundTag(TAG_DATA);
            for (String key : data.getKeySet()) {
                NBTBase entry = data.getTag(key);
                if (!(entry instanceof NBTTagCompound compound)) {
                    continue;
                }
                ItemStack book = new ItemStack(compound.copy());
                if (book.isEmpty() || isAkashicTomeItem(book)) {
                    continue;
                }
                book = clean(book);
                if (!book.isEmpty()) {
                    books.add(book);
                }
            }
        }
        return books;
    }

    /** A copy of the stack without any of Akashic Tome's tags or the name it gave the item. */
    private static ItemStack clean(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        NBTTagCompound tag = copy.getTagCompound();
        if (tag == null) {
            return copy;
        }
        boolean renamedByTome = tag.hasKey(TAG_DISPLAY_NAME) || tag.getBoolean(TAG_MORPHING);
        List<String> remove = new ArrayList<>();
        for (String key : tag.getKeySet()) {
            if (key.startsWith(PREFIX)) {
                remove.add(key);
            }
        }
        remove.forEach(tag::removeTag);
        if (renamedByTome) {
            copy.clearCustomName();
        }
        if (copy.hasTagCompound() && copy.getTagCompound().isEmpty()) {
            copy.setTagCompound(null);
        }
        return copy;
    }
}
