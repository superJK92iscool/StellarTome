package stellartome.mc;

import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Books stored in data components: Minecraft 1.21.1 and newer. */
public final class TomeStacks {
    /** {@code stellartome:books}, on the tome. */
    public static final DataComponentType<BookMap> BOOKS = DataComponentType.<BookMap>builder()
            .persistent(BookMap.CODEC).networkSynchronized(BookMap.STREAM_CODEC).build();
    /** {@code stellartome:turned}, on a tome turned into a book. */
    public static final DataComponentType<Turned> TURNED = DataComponentType.<Turned>builder()
            .persistent(Turned.CODEC).networkSynchronized(Turned.STREAM_CODEC).build();

    /** The mods whose tomes can be converted: Akashic Tome and Eccentric Tome. */
    private static final String[] OTHER_TOMES = {"akashictome:", "eccentrictome:"};
    private static final String ECCENTRIC_TURNED = "eccentrictome:is_active_book";
    /** A tome's NBT from before data components, which Minecraft moves into custom_data when a world is upgraded. */
    private static final String OLD_DATA = "stellartome:data";

    /** Where items that are many different books keep which one they are. */
    private static final String[] BOOK_ID_COMPONENTS = {
            "patchouli:book", "modonomicon:book_id", "guideme:guide_id",
    };

    /** The registries, for reading items out of NBT. Set whenever a recipe is checked or a tome ticks. */
    static volatile HolderLookup.Provider registries;

    private TomeStacks() {
    }

    /** A tome that isn't turned into a book. */
    static boolean isTome(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModernTome.tome;
    }

    static boolean isTurned(ItemStack stack) {
        return !isTome(stack) && stack.get(TURNED) != null;
    }

    static String turnedKey(ItemStack stack) {
        Turned turned = stack.get(TURNED);
        return turned == null ? "" : turned.key();
    }

    // ---- Books in a tome

    static Map<String, ItemStack> books(ItemStack stack) {
        Turned turned = isTome(stack) ? null : stack.get(TURNED);
        BookMap books = turned != null ? turned.others() : stack.get(BOOKS);
        return books == null ? new TreeMap<>() : books.copy();
    }

    static void setBooks(ItemStack stack, Map<String, ItemStack> books) {
        if (books.isEmpty()) {
            stack.remove(BOOKS);
        } else {
            stack.set(BOOKS, new BookMap(books));
        }
    }

    /** Picks up the books of a tome from a world that was upgraded from 1.20.1. */
    static void normalize(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = custom == null ? null : custom.copyTag();
        if (tag == null || !tag.contains(OLD_DATA)) {
            return;
        }
        Map<String, ItemStack> books = books(stack);
        collect(tag.get(OLD_DATA), null, books);
        tag.remove(OLD_DATA);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        setBooks(stack, books);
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
        ItemStack bare = ModernTome.one(tome);
        bare.remove(BOOKS);
        Component name = book.getHoverName();
        book.set(TURNED, new Turned(key, new BookMap(books), bare,
                Optional.ofNullable(book.get(DataComponents.CUSTOM_NAME))));
        book.set(DataComponents.CUSTOM_NAME, Compat.turnedName(name));
        return book;
    }

    static ItemStack revert(ItemStack stack) {
        Turned turned = stack.get(TURNED);
        if (turned == null) {
            return stack;
        }
        ItemStack book = ModernTome.one(stack);
        book.remove(TURNED);
        if (turned.originalName().isPresent()) {
            book.set(DataComponents.CUSTOM_NAME, turned.originalName().get());
        } else {
            book.remove(DataComponents.CUSTOM_NAME);
        }
        Map<String, ItemStack> books = turned.others().copy();
        ModernTome.put(books, turned.key(), book);
        ItemStack tome = turned.tome().copy();
        setBooks(tome, books);
        return tome;
    }

    // ---- Telling books apart

    static String bookId(ItemStack stack) {
        for (TypedDataComponent<?> component : stack.getComponents()) {
            String type = typeId(component);
            for (String id : BOOK_ID_COMPONENTS) {
                if (id.equals(type)) {
                    return component.value().toString();
                }
            }
        }
        return "";
    }

    /** Title and author of a written book, or the pages of a book and quill. */
    static String writing(ItemStack stack) {
        var written = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (written != null) {
            return written.title().raw() + "\0" + written.author();
        }
        var writable = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
        return writable == null ? "" : writable.pages().toString();
    }

    private static String typeId(TypedDataComponent<?> component) {
        return String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type()));
    }

    static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    // ---- Akashic Tome and Eccentric Tome. Their own classes and component layouts aren't used: any items found in
    // components (or old NBT) named akashictome:... or eccentrictome:... are their books.

    /** Whether a component or NBT name belongs to one of the other tomes. */
    private static boolean isOtherName(String name) {
        for (String prefix : OTHER_TOMES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** One of the other tomes' items, not turned into a book. */
    private static boolean isOtherItem(ItemStack stack) {
        String id = ModernTome.itemId(stack);
        return isOtherName(id) && id.endsWith(":tome");
    }

    static boolean isOtherTome(ItemStack stack) {
        return !stack.isEmpty() && !isTome(stack) && (isOtherItem(stack) || !otherParts(stack).isEmpty());
    }

    /** All books of an Akashic or Eccentric Tome, including the one it is currently turned into. */
    static Map<String, ItemStack> otherBooks(ItemStack stack) {
        Map<String, ItemStack> books = new TreeMap<>();
        for (Tag part : otherParts(stack)) {
            collect(part, null, books);
        }
        if (!isOtherItem(stack)) {
            ItemStack current = clean(stack);
            if (hasComponent(stack, ECCENTRIC_TURNED)) {
                // Its list still has the book it is turned into; the one in hand may have changed since.
                String identity = ModernTome.identity(current);
                for (Map.Entry<String, ItemStack> entry : books.entrySet()) {
                    if (ModernTome.identity(entry.getValue()).equals(identity)) {
                        entry.setValue(current);
                        return books;
                    }
                }
            }
            ModernTome.put(books, null, current);
        }
        return books;
    }

    private static boolean hasComponent(ItemStack stack, String id) {
        for (TypedDataComponent<?> component : stack.getComponents()) {
            if (typeId(component).equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static List<Tag> otherParts(ItemStack stack) {
        List<Tag> parts = new ArrayList<>();
        for (TypedDataComponent<?> component : stack.getComponents()) {
            if (isOtherName(typeId(component))) {
                parts.add(component.encodeValue(ops()).result().orElseGet(CompoundTag::new));
            }
        }
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null) {
            CompoundTag tag = custom.copyTag();
            for (String name : Compat.keys(tag)) {
                if (isOtherName(name)) {
                    parts.add(tag.get(name));
                }
            }
        }
        return parts;
    }

    private static DynamicOps<Tag> ops() {
        HolderLookup.Provider provider = registries;
        return provider == null ? NbtOps.INSTANCE : provider.createSerializationContext(NbtOps.INSTANCE);
    }

    /** Finds item stacks anywhere inside the tag. {@code key} is the name the tag was stored under, if any. */
    private static void collect(Tag tag, String key, Map<String, ItemStack> into) {
        if (tag instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                collect(list.get(i), null, into);
            }
        } else if (tag instanceof CompoundTag compound) {
            ItemStack book = readItem(compound);
            if (!book.isEmpty()) {
                if (!isTome(book) && !isOtherItem(book)) {
                    ModernTome.put(into, key, clean(book));
                }
                return;
            }
            for (String name : Compat.keys(compound)) {
                // Eccentric Tome used to number the books of each mod; a number says nothing about the book.
                collect(compound.get(name), name.matches("\\d+") ? null : name, into);
            }
        }
    }

    private static ItemStack readItem(CompoundTag tag) {
        if (!tag.contains("id")) {
            return ItemStack.EMPTY;
        }
        CompoundTag item = tag;
        if (tag.contains("Count")) {
            // The format from before data components: {id, Count, tag}.
            item = new CompoundTag();
            item.put("id", tag.get("id"));
            item.putInt("count", 1);
            if (tag.get("tag") instanceof CompoundTag old) {
                CompoundTag components = new CompoundTag();
                CompoundTag rest = old.copy();
                rest.remove("stellartome:definedMod");
                Tag patchouli = rest.get("patchouli:book");
                if (patchouli != null) {
                    components.put("patchouli:book", patchouli);
                    rest.remove("patchouli:book");
                }
                if (!rest.isEmpty()) {
                    components.put("minecraft:custom_data", rest);
                }
                item.put("components", components);
            }
        }
        return ItemStack.CODEC.parse(ops(), item).result().orElse(ItemStack.EMPTY);
    }

    /** A single book without anything the other tomes put on it (including the name it gives a turned tome). */
    private static ItemStack clean(ItemStack stack) {
        ItemStack copy = ModernTome.one(stack);
        List<DataComponentType<?>> remove = new ArrayList<>();
        for (TypedDataComponent<?> component : copy.getComponents()) {
            if (isOtherName(typeId(component))) {
                remove.add(component.type());
            }
        }
        boolean marked = !remove.isEmpty();
        remove.forEach(copy::remove);
        CustomData custom = copy.get(DataComponents.CUSTOM_DATA);
        if (custom != null) {
            CompoundTag tag = custom.copyTag();
            for (String name : Compat.keys(tag)) {
                if (isOtherName(name)) {
                    tag.remove(name);
                    marked = true;
                }
            }
            CustomData.set(DataComponents.CUSTOM_DATA, copy, tag);
        }
        if (marked) {
            copy.remove(DataComponents.CUSTOM_NAME);
        }
        return copy;
    }
}
