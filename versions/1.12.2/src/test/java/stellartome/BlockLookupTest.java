package stellartome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import stellartome.core.BookRules;
import stellartome.core.TomeSettings;

/** Which stored book a block's mod switches to. Vanilla items stand in for mod books. */
class BlockLookupTest {
    @BeforeAll
    static void setUp() {
        Bootstrap.register();
        if (ModItems.TOME == null) {
            ModItems.TOME = new ItemTome();
        }
    }

    @AfterEach
    void resetConfig() {
        TomeSettings.modAliases = new String[0];
    }

    private static Map<String, ItemStack> books() {
        Map<String, ItemStack> books = new TreeMap<>();
        books.put("botania", new ItemStack(Items.WRITTEN_BOOK));
        books.put("rftools1", new ItemStack(Items.WRITABLE_BOOK));
        books.put("xnet", new ItemStack(Items.ENCHANTED_BOOK));
        return books;
    }

    @Test
    void matchesByKey() {
        assertEquals("botania", BlockLookup.findBookKey(books(), "botania"));
        assertEquals("xnet", BlockLookup.findBookKey(books(), "xnet"));
    }

    @Test
    void trailingDigitsOnTheKeyAreIgnored() {
        assertEquals("rftools1", BlockLookup.findBookKey(books(), "rftools"));
    }

    @Test
    void unknownModHasNoBook() {
        assertNull(BlockLookup.findBookKey(books(), "thermalexpansion"));
    }

    @Test
    void aliasesSendABlockModToAnotherModsBook() {
        TomeSettings.modAliases = new String[] {"myaddon=botania"};
        assertEquals("botania", BlockLookup.findBookKey(books(), BookRules.canonical("myaddon")));
    }

    @Test
    void builtInAliasForImmersivePetroleum() {
        assertEquals("immersiveengineering", BookRules.canonical("immersivepetroleum"));
    }

    @Test
    void turnedTomeAlreadyOnTheRightBookStaysPut() throws Exception {
        ItemStack tome = new ItemStack(ModItems.TOME);
        tome.setTagCompound(JsonToNBT.getTagFromJson("{\"stellartome:data\": {"
                + "botania: {id: \"minecraft:written_book\", Count: 1b, Damage: 0s},"
                + "xnet: {id: \"minecraft:enchanted_book\", Count: 1b, Damage: 0s}}}"));
        ItemStack morphed = TomeData.morph(tome, "botania");
        assertNull(BlockLookup.bookKeyFor(morphed, "botania"), "already the Botania book");
        assertEquals("xnet", BlockLookup.bookKeyFor(morphed, "xnet"), "switches to another mod's book");
        assertEquals("botania", BlockLookup.bookKeyFor(tome, "botania"));
    }
}
