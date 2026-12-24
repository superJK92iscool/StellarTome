package stellartome.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class BookRulesTest {
    @Test
    void whatFitsInTheTome() {
        assertTrue(BookRules.canStore("botania:lexicon", 0));
        assertTrue(BookRules.canStore("matteroverdrive:data_pad", 0));
        assertTrue(BookRules.canStore("minecraft:written_book", 0));
        assertFalse(BookRules.canStore("minecraft:bookshelf", 0));
        assertFalse(BookRules.canStore("botania:wand", 0));
    }

    @Test
    void duplicates() {
        assertTrue(BookRules.anyDuplicate(List.of("a"), List.of("a")));
        assertTrue(BookRules.anyDuplicate(List.of(), List.of("b", "b")));
        assertFalse(BookRules.anyDuplicate(List.of("a"), List.of("b", "c")));
    }

    @Test
    void findsTheBookForAMod() {
        Map<String, String> books = new TreeMap<>(Map.of("botania", "patchouli:guide_book", "rftools1", "x:book"));
        assertEquals("rftools1", find(books, "rftools"));
        assertEquals("botania", find(books, "botania"));
        assertNull(find(books, "thermal"));
    }

    private static String find(Map<String, String> books, String mod) {
        return BookRules.findBook(books, mod, (key, item) -> BookRules.modsOf(key, null, item));
    }

    @Test
    void uniqueKeys() {
        assertEquals("a", BookRules.uniqueKey(Set.of(), "a"));
        assertEquals("a2", BookRules.uniqueKey(Set.of("a", "a1"), "a"));
    }
}
