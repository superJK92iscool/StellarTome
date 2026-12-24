package stellartome;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import stellartome.core.BookRules;

/**
 * Converting Akashic Tomes, following "Converting an Akashic Tome" in {@code docs/FORMAT.md}: the same book layout
 * as Stellar Tome's under the {@code akashictome:} prefix. No Akashic Tome code is used; its jar is not needed.
 */
public final class AkashicCompat {
    public static final ResourceLocation TOME_ID = new ResourceLocation("akashictome", "tome");
    private static final String PREFIX = "akashictome:";
    private static final String TAG_DATA = "akashictome:data";
    private static final String TAG_MORPHING = "akashictome:is_morphing";
    private static final String TAG_DEFINED_MOD = "akashictome:definedMod";

    private AkashicCompat() {
    }

    public static boolean isAkashicTomeItem(ItemStack stack) {
        return !stack.isEmpty() && TOME_ID.equals(stack.getItem().getRegistryName());
    }

    /** An Akashic Tome: the tome item, or any other item marked as a tome turned into a book. */
    public static boolean isAkashicStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (isAkashicTomeItem(stack)) {
            return true;
        }
        if (TomeData.isTome(stack)) {
            // A Stellar Tome made from a script written for Akashic Tome may carry the flag; it is still ours.
            return false;
        }
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.getBoolean(TAG_MORPHING);
    }

    /**
     * All books of an Akashic Tome stack by key, including the book a turned tome currently is (under its
     * {@code akashictome:definedMod}, or its natural key if it has none).
     */
    public static Map<String, ItemStack> extractBookMap(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (!isAkashicStack(stack)) {
            return books;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey(TAG_DATA, Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound data = tag.getCompoundTag(TAG_DATA);
            for (String key : data.getKeySet()) {
                if (!data.hasKey(key, Constants.NBT.TAG_COMPOUND)) {
                    continue;
                }
                ItemStack book = new ItemStack(data.getCompoundTag(key).copy());
                if (book.isEmpty() || isAkashicTomeItem(book) || TomeData.isTome(book)) {
                    continue;
                }
                books.put(BookRules.uniqueKey(books.keySet(), key), clean(book));
            }
        }
        if (!isAkashicTomeItem(stack)) {
            // Turned into a book: the stack itself is one of the books.
            String key = tag != null ? tag.getString(TAG_DEFINED_MOD) : "";
            ItemStack current = clean(stack);
            if (!current.isEmpty()) {
                if (key.isEmpty()) {
                    TomeData.putBook(books, current);
                } else {
                    books.put(BookRules.uniqueKey(books.keySet(), key), current);
                }
            }
        }
        return books;
    }

    /**
     * A copy of the stack without any {@code akashictome:} tags. A stack marked as a turned tome also loses its
     * custom name, which is the tome's name for it.
     */
    public static ItemStack clean(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        NBTTagCompound tag = copy.getTagCompound();
        if (tag == null) {
            return copy;
        }
        boolean renamedByTome = tag.getBoolean(TAG_MORPHING);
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
