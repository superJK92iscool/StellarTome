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
        for (String book : new String[] {"materials_and_you", "puny_smelting", "mighty_smelting", "tinkers_gadgetry",
                "fantastic_foundry", "encyclopedia"}) {
            assertTrue(BookRules.canStore("tconstruct:" + book, 0));
        }
    }

    @Test
    void itemsThatAreUsedUpAreRefused() {
        for (String item : new String[] {"silentgear:blueprint_package", "lootbags:lootbag", "cfm:present_blue",
                "Thaumcraft:ItemLootBag", "twilightforest:death_tome_spawn_egg", "tombstone:scroll_of_knowledge"}) {
            assertFalse(BookRules.canStore(item, 0), item);
            assertFalse(BookRules.canForce(item, 0), item);
        }
        assertTrue(BookRules.canStore("silentgear:guide_book", 0));
        assertTrue(BookRules.canStore("silentgear:blueprint_book", 0));
        assertTrue(BookRules.canForce("somemod:cabbage_legend", 0));
        String[] whitelist = TomeSettings.whitelistedItems;
        try {
            TomeSettings.whitelistedItems = new String[] {"somemod:guide_scroll"};
            assertTrue(BookRules.canStore("somemod:guide_scroll", 0));
        } finally {
            TomeSettings.whitelistedItems = whitelist;
        }
    }

    @Test
    void whatTheAddButtonTakes() {
        assertTrue(BookRules.canForce("botania:wand", 0));
        assertTrue(BookRules.canForce("minecraft:written_book", 0));
        assertFalse(BookRules.canForce("minecraft:ender_pearl", 0));
        String[] blacklist = TomeSettings.blacklistedItems;
        try {
            TomeSettings.blacklistedItems = new String[] {"botania:wand"};
            assertFalse(BookRules.canForce("botania:wand", 0));
            TomeSettings.forceAdd = false;
            assertFalse(BookRules.canForce("botania:rod", 0));
            assertTrue(BookRules.canForce("botania:lexicon", 0));
        } finally {
            TomeSettings.blacklistedItems = blacklist;
            TomeSettings.forceAdd = true;
        }
        assertEquals(12, BookRules.slotOf(BookRules.slotKey(12, "botania:wand")));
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
