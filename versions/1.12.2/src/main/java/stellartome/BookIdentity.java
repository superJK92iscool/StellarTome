package stellartome;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/**
 * Decides when two books are "the same book", so the tome can refuse duplicates.
 *
 * <p>Normally that is the same item and metadata; NBT is ignored because it mostly holds reading state (open page,
 * bookmarks, scan settings) that differs between copies of one book. Some items are one item for many different
 * books and keep the book's identity in NBT, so for those the identifying tag is part of the key:
 * <ul>
 * <li>Patchouli: every book is {@code patchouli:guide_book}; {@code patchouli:book} names the book.</li>
 * <li>GuideME: {@code guideme:guide}; {@code guide} names the guide.</li>
 * <li>Written books: title and author.</li>
 * <li>Book and quill: the whole contents.</li>
 * </ul>
 */
public final class BookIdentity {
    private BookIdentity() {
    }

    /** The identity key of a stack, or null for an empty stack. */
    @Nullable
    public static String keyOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = stack.getItem().getRegistryName();
        if (id == null) {
            return null;
        }
        return key(id.toString(), stack.getMetadata(), stack.getTagCompound());
    }

    /** The identity key for an item id, metadata and NBT. */
    public static String key(String itemId, int meta, @Nullable NBTTagCompound tag) {
        String base = itemId + "@" + meta;
        switch (itemId) {
            case "patchouli:guide_book":
                return base + "#" + string(tag, "patchouli:book");
            case "guideme:guide":
                return base + "#" + string(tag, "guide");
            case "minecraft:written_book":
                return base + "#" + string(tag, "title") + "\u0000" + string(tag, "author");
            case "minecraft:writable_book":
                return base + "#" + (tag == null ? "" : withoutTomeTags(tag).toString());
            default:
                return base;
        }
    }

    private static String string(@Nullable NBTTagCompound tag, String key) {
        return tag == null ? "" : tag.getString(key);
    }

    /** A copy of the tag without anything the tome or Akashic Tome added. */
    private static NBTTagCompound withoutTomeTags(NBTTagCompound tag) {
        NBTTagCompound copy = tag.copy();
        for (String key : new HashSet<>(copy.getKeySet())) {
            if (key.startsWith("stellartome:") || key.startsWith("akashictome:") || key.equals("display")) {
                copy.removeTag(key);
            }
        }
        return copy;
    }

    /** The keys of all the given books. */
    public static Set<String> keysOf(Collection<ItemStack> books) {
        Set<String> keys = new HashSet<>();
        for (ItemStack book : books) {
            String key = keyOf(book);
            if (key != null) {
                keys.add(key);
            }
        }
        return keys;
    }

    /**
     * Whether any of {@code added} is already in {@code existing}, or appears twice in {@code added}.
     */
    public static boolean anyDuplicate(Collection<ItemStack> existing, Collection<ItemStack> added) {
        Set<String> seen = keysOf(existing);
        for (ItemStack book : added) {
            String key = keyOf(book);
            if (key != null && !seen.add(key)) {
                return true;
            }
        }
        return false;
    }
}
