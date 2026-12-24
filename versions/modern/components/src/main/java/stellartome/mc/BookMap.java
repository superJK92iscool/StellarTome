package stellartome.mc;

import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;

/** The books in a tome by key, as a data component value: never changed after it is made, and compared by contents. */
public final class BookMap {
    public static final BookMap EMPTY = new BookMap(Map.of());

    private static final Codec<Map<String, ItemStack>> STRICT = Codec.unboundedMap(Codec.STRING, ItemStack.CODEC);
    /** Reading skips books that no longer exist (their mod was removed) instead of losing the whole tome. */
    public static final Codec<BookMap> CODEC = Codec.of(
            STRICT.comap(map -> map.books),
            Codec.unboundedMap(Codec.STRING, Codec.PASSTHROUGH).map(raw -> {
                Map<String, ItemStack> books = new TreeMap<>();
                raw.forEach((key, value) -> ItemStack.CODEC.parse(value)
                        .resultOrPartial(error -> LogManager.getLogger("Stellar Tome")
                                .warn("Dropping the book '{}' from a tome: {}", key, error))
                        .ifPresent(book -> books.put(key, book)));
                return new BookMap(books);
            }));
    public static final StreamCodec<RegistryFriendlyByteBuf, BookMap> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, String, ItemStack, Map<String, ItemStack>>map(
                    HashMap::new, ByteBufCodecs.STRING_UTF8, ItemStack.STREAM_CODEC)
                    .map(BookMap::new, map -> map.books);

    private final SortedMap<String, ItemStack> books;

    BookMap(Map<String, ItemStack> source) {
        SortedMap<String, ItemStack> copy = new TreeMap<>();
        source.forEach((key, book) -> {
            if (!book.isEmpty()) {
                copy.put(key, ModernTome.one(book));
            }
        });
        books = Collections.unmodifiableSortedMap(copy);
    }

    boolean isEmpty() {
        return books.isEmpty();
    }

    /** A new map with copies of the books. */
    Map<String, ItemStack> copy() {
        Map<String, ItemStack> copy = new TreeMap<>();
        books.forEach((key, book) -> copy.put(key, book.copy()));
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof BookMap map) || !books.keySet().equals(map.books.keySet())) {
            return false;
        }
        return books.entrySet().stream().allMatch(e -> ItemStack.matches(e.getValue(), map.books.get(e.getKey())));
    }

    @Override
    public int hashCode() {
        int hash = 0;
        for (Map.Entry<String, ItemStack> entry : books.entrySet()) {
            hash = hash * 31 + entry.getKey().hashCode();
            hash = hash * 31 + ItemStack.hashItemAndComponents(entry.getValue());
        }
        return hash;
    }

    @Override
    public String toString() {
        return "BookMap" + books;
    }
}
