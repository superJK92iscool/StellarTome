package stellartome;

import cpw.mods.fml.common.registry.GameData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import stellartome.core.BookRules;

/**
 * Reads and writes the books stored in a tome, turns a tome into one of its books and back, and reads Akashic Tomes.
 * The NBT layout is specified in {@code docs/FORMAT.md}. Empty stacks are null on this version.
 */
public final class TomeData {
    private static final String TAG_DATA = "stellartome:data";
    private static final String TAG_MORPHING = "stellartome:is_morphing";
    private static final String TAG_DEFINED_MOD = "stellartome:definedMod";
    private static final String TAG_TOME = "stellartome:tome";
    private static final String TAG_ORIGINAL_NAME = "stellartome:originalName";

    private static final String AKASHIC = "akashictome:";
    private static final String AKASHIC_TOME = "akashictome:tome";
    private static final String AKASHIC_DATA = "akashictome:data";
    private static final String AKASHIC_MORPHING = "akashictome:is_morphing";
    private static final String AKASHIC_DEFINED_MOD = "akashictome:definedMod";

    private TomeData() {
    }

    // ---- What a stack is

    /** The item's registry name, such as {@code Botania:lexicon}. */
    public static String itemId(ItemStack stack) {
        String id = stack == null || stack.getItem() == null ? null
                : GameData.getItemRegistry().getNameForObject(stack.getItem());
        return id == null ? "" : id;
    }

    /** A tome that isn't turned into a book. */
    public static boolean isTome(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemTome;
    }

    /** A tome that is currently turned into one of its books. */
    public static boolean isTurned(ItemStack stack) {
        return stack != null && !isTome(stack) && stack.hasTagCompound()
                && stack.getTagCompound().getBoolean(TAG_MORPHING);
    }

    public static String turnedKey(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString(TAG_DEFINED_MOD) : "";
    }

    /** An Akashic Tome: the tome item, or any other item marked as a tome turned into a book. */
    public static boolean isAkashic(ItemStack stack) {
        return stack != null && !isTome(stack) && (AKASHIC_TOME.equals(itemId(stack))
                || stack.hasTagCompound() && stack.getTagCompound().getBoolean(AKASHIC_MORPHING));
    }

    public static boolean canStore(ItemStack stack) {
        return isNoTome(stack) && BookRules.canStore(itemId(stack), stack.getItemDamage());
    }

    private static boolean isNoTome(ItemStack stack) {
        return stack != null && !isTome(stack) && !isTurned(stack) && !isAkashic(stack);
    }

    /** Whether the add button takes it. Leaves out what is used up or breaks, as the turned tome would go with it. */
    static boolean canAdd(ItemStack stack) {
        return canStore(stack) || isNoTome(stack) && BookRules.canForce(itemId(stack), stack.getItemDamage())
                && !(stack.getItem() instanceof ItemBlock) && !(stack.getItem() instanceof ItemFood)
                && !stack.isItemStackDamageable();
    }

    /** What the player carries that can be added to the tome and isn't in it yet, by {@link BookRules#slotKey}. */
    public static Map<String, ItemStack> addable(EntityPlayer player, ItemStack tome) {
        List<String> inside = identities(books(tome).values());
        Map<String, ItemStack> found = new LinkedHashMap<>();
        for (int slot = 0; slot < player.inventory.mainInventory.length; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (canAdd(stack) && !inside.contains(identity(stack))) {
                found.put(BookRules.slotKey(slot, itemId(stack)), stack);
            }
        }
        return found;
    }

    /** What makes two books the same book: item and metadata, plus the contents for vanilla written books. */
    public static String identity(ItemStack book) {
        String id = itemId(book) + "@" + book.getItemDamage();
        NBTTagCompound tag = book.getTagCompound();
        if (tag == null || !id.startsWith("minecraft:")) {
            return id;
        }
        return id + "#" + (tag.hasKey("title") ? tag.getString("title") + "\0" + tag.getString("author")
                : tag.getTagList("pages", Constants.NBT.TAG_STRING).toString());
    }

    public static List<String> identities(Iterable<ItemStack> books) {
        List<String> ids = new ArrayList<>();
        books.forEach(book -> ids.add(identity(book)));
        return ids;
    }

    public static ItemStack one(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        return copy;
    }

    // ---- Books in a tome

    /** The books stored in a tome (or the other books of a turned one) by key, without any of the tome's tags. */
    public static Map<String, ItemStack> books(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (stack != null && stack.hasTagCompound()) {
            read(stack.getTagCompound(), TAG_DATA, books);
            // The same layout under Akashic Tome's prefix, from pack scripts.
            read(stack.getTagCompound(), AKASHIC_DATA, books);
        }
        return books;
    }

    private static void read(NBTTagCompound tag, String name, Map<String, ItemStack> into) {
        NBTTagCompound data = tag.getCompoundTag(name);
        for (Object key : data.func_150296_c()) {
            if (!data.hasKey((String) key, Constants.NBT.TAG_COMPOUND)) {
                continue;
            }
            ItemStack book = ItemStack.loadItemStackFromNBT(data.getCompoundTag((String) key));
            if (book != null && !isTome(book) && !AKASHIC_TOME.equals(itemId(book))) {
                into.put(BookRules.uniqueKey(into.keySet(), (String) key), clean(book));
            }
        }
    }

    public static void setBooks(ItemStack stack, Map<String, ItemStack> books) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.removeTag(AKASHIC_DATA);
        tag.removeTag(AKASHIC_MORPHING);
        NBTTagCompound data = new NBTTagCompound();
        for (Map.Entry<String, ItemStack> entry : books.entrySet()) {
            ItemStack stored = one(entry.getValue());
            if (!stored.hasTagCompound()) {
                stored.setTagCompound(new NBTTagCompound());
            }
            stored.getTagCompound().setString(TAG_DEFINED_MOD, entry.getKey());
            data.setTag(entry.getKey(), stored.writeToNBT(new NBTTagCompound()));
        }
        if (data.hasNoTags()) {
            tag.removeTag(TAG_DATA);
        } else {
            tag.setTag(TAG_DATA, data);
        }
        stack.setTagCompound(tag.hasNoTags() ? null : tag);
    }

    /** Moves books given under Akashic Tome's prefix into the tome's own tags. */
    public static void normalize(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && (tag.hasKey(AKASHIC_DATA) || tag.hasKey(AKASHIC_MORPHING))) {
            setBooks(stack, books(stack));
        }
    }

    /** Puts a book into the map under the key, or its item's mod if there is none (made unique). */
    public static void put(Map<String, ItemStack> books, String key, ItemStack book) {
        String base = key == null || key.isEmpty() ? BookRules.namespace(itemId(book)).toLowerCase(Locale.ROOT) : key;
        books.put(BookRules.uniqueKey(books.keySet(), base), one(book));
    }

    // ---- Turning into a book and back

    /** The stack turned into the book under the key, or null if there is none. */
    public static ItemStack turnInto(ItemStack stack, String key) {
        ItemStack tome = isTurned(stack) ? revert(stack) : stack;
        if (!isTome(tome)) {
            return null;
        }
        Map<String, ItemStack> books = books(tome);
        ItemStack book = books.remove(key);
        if (book == null) {
            return null;
        }
        String name = book.getDisplayName();
        boolean renamed = book.hasDisplayName();
        setBooks(book, books);
        NBTTagCompound tag = book.hasTagCompound() ? book.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(TAG_MORPHING, true);
        tag.setString(TAG_DEFINED_MOD, key);
        ItemStack bare = one(tome);
        setBooks(bare, new TreeMap<>());
        if (bare.hasTagCompound()) {
            tag.setTag(TAG_TOME, bare.getTagCompound());
        }
        if (renamed) {
            tag.setString(TAG_ORIGINAL_NAME, name);
        }
        book.setTagCompound(tag);
        book.setStackDisplayName(EnumChatFormatting.RESET
                + StatCollector.translateToLocalFormatted("item.stellartome.tome.morphed_name", name));
        return book;
    }

    public static ItemStack revert(ItemStack turned) {
        if (!isTurned(turned)) {
            return turned;
        }
        Map<String, ItemStack> books = books(turned);
        NBTTagCompound tag = turned.getTagCompound();
        ItemStack book = one(turned);
        for (String remove : new String[] {TAG_DATA, TAG_MORPHING, TAG_DEFINED_MOD, TAG_TOME, TAG_ORIGINAL_NAME}) {
            book.getTagCompound().removeTag(remove);
        }
        clearName(book);
        if (tag.hasKey(TAG_ORIGINAL_NAME)) {
            book.setStackDisplayName(tag.getString(TAG_ORIGINAL_NAME));
        }
        put(books, tag.getString(TAG_DEFINED_MOD), book);
        ItemStack tome = new ItemStack(ItemTome.INSTANCE);
        if (tag.hasKey(TAG_TOME)) {
            tome.setTagCompound((NBTTagCompound) tag.getCompoundTag(TAG_TOME).copy());
        }
        setBooks(tome, books);
        return tome;
    }

    /** Removes the custom name, and tags left empty. */
    private static void clearName(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        if (tag.hasKey("display", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound display = tag.getCompoundTag("display");
            display.removeTag("Name");
            if (display.hasNoTags()) {
                tag.removeTag("display");
            }
        }
        if (tag.hasNoTags()) {
            stack.setTagCompound(null);
        }
    }

    // ---- Akashic Tome

    /** All books of an Akashic Tome, including the one it is currently turned into. */
    public static Map<String, ItemStack> akashicBooks(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        if (stack.hasTagCompound()) {
            read(stack.getTagCompound(), AKASHIC_DATA, books);
        }
        if (!AKASHIC_TOME.equals(itemId(stack))) {
            put(books, stack.getTagCompound().getString(AKASHIC_DEFINED_MOD), clean(stack));
        }
        return books;
    }

    /** A single book without any tags of either tome, or the name a turned Akashic Tome gave it. */
    private static ItemStack clean(ItemStack stack) {
        ItemStack copy = one(stack);
        NBTTagCompound tag = copy.getTagCompound();
        if (tag == null) {
            return copy;
        }
        if (tag.getBoolean(AKASHIC_MORPHING)) {
            clearName(copy);
        }
        for (Object name : new ArrayList<Object>(tag.func_150296_c())) {
            if (((String) name).startsWith(AKASHIC) || name.equals(TAG_DEFINED_MOD)) {
                tag.removeTag((String) name);
            }
        }
        if (tag.hasNoTags()) {
            copy.setTagCompound(null);
        }
        return copy;
    }
}
