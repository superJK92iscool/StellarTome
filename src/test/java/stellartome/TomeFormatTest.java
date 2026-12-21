package stellartome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The tome against docs/FORMAT.md. Vanilla items stand in for mod books.
 */
class TomeFormatTest {
    @BeforeAll
    static void setUp() {
        Bootstrap.register();
        if (ModItems.TOME == null) {
            ModItems.TOME = new ItemTome();
        }
    }

    /** Shaped like FTB Sky Odyssey's preloaded tome script; {@code %s} is the prefix (stellartome / akashictome). */
    private static final String SCRIPT = "{"
            + "\"%1$s:is_morphing\": 1b,"
            + "\"%1$s:data\": {"
            + "  rftools1: {id: \"minecraft:writable_book\", Count: 1b, Damage: 0s,"
            + "             tag: {\"%1$s:definedMod\": \"rftools1\"}},"
            + "  botania: {id: \"minecraft:written_book\", Count: 1b, Damage: 0s,"
            + "            tag: {\"%1$s:definedMod\": \"botania\", title: \"Lexica\", author: \"V\"}},"
            + "  cookingforblockheads: {id: \"minecraft:enchanted_book\", Count: 1b, Damage: 1s,"
            + "            tag: {\"%1$s:definedMod\": \"cookingforblockheads\"}}"
            + "}}";

    private static ItemStack tomeWith(String nbt) throws Exception {
        ItemStack tome = new ItemStack(ModItems.TOME);
        tome.setTagCompound(JsonToNBT.getTagFromJson(nbt));
        return tome;
    }

    private static String id(ItemStack stack) {
        return stack.getItem().getRegistryName().toString();
    }

    @Test
    void scriptWithOnlyTheModidSwappedWorks() throws Exception {
        ItemStack tome = tomeWith(String.format(SCRIPT, "stellartome"));
        Map<String, ItemStack> books = TomeData.getBookMap(tome);
        assertEquals(List.of("botania", "cookingforblockheads", "rftools1"), List.copyOf(books.keySet()));
        assertEquals("minecraft:written_book", id(books.get("botania")));
        assertEquals(1, books.get("cookingforblockheads").getMetadata(), "Damage is kept");
        assertFalse(TomeData.isMorphed(tome), "is_morphing on the tome item itself is ignored");
        assertFalse(AkashicCompat.isAkashicStack(tome));
    }

    @Test
    void unchangedAkashicScriptIsReadAndConverted() throws Exception {
        ItemStack tome = tomeWith(String.format(SCRIPT, "akashictome"));
        Map<String, ItemStack> before = TomeData.getBookMap(tome);
        assertEquals(3, before.size());
        assertFalse(before.get("botania").getTagCompound().hasKey("akashictome:definedMod"));
        assertFalse(AkashicCompat.isAkashicStack(tome), "a Stellar Tome is never treated as an Akashic one");

        assertTrue(TomeData.normalize(tome));
        NBTTagCompound tag = tome.getTagCompound();
        assertFalse(tag.hasKey("akashictome:data"));
        assertFalse(tag.hasKey("akashictome:is_morphing"));
        assertTrue(tag.hasKey(TomeData.TAG_DATA));
        assertEquals(before.keySet(), TomeData.getBookMap(tome).keySet(), "keys are kept");
        assertFalse(TomeData.normalize(tome), "nothing left to do the second time");
    }

    @Test
    void storedBooksCarryTheirKey() throws Exception {
        ItemStack tome = tomeWith(String.format(SCRIPT, "akashictome"));
        TomeData.normalize(tome);
        NBTTagCompound stored = tome.getTagCompound().getCompoundTag(TomeData.TAG_DATA).getCompoundTag("rftools1");
        assertEquals("rftools1", stored.getCompoundTag("tag").getString(TomeData.TAG_DEFINED_MOD));
    }

    @Test
    void oldDevBuildListIsRead() throws Exception {
        ItemStack tome = tomeWith("{\"stellartome:books\": [{id: \"minecraft:written_book\", Count: 1b, Damage: 0s,"
                + " tag: {title: \"A\", author: \"B\"}}, {id: \"minecraft:written_book\", Count: 1b, Damage: 0s,"
                + " tag: {title: \"C\", author: \"D\"}}]}");
        assertEquals(List.of("minecraft", "minecraft1"), List.copyOf(TomeData.getBookMap(tome).keySet()));
        assertTrue(TomeData.normalize(tome));
        assertFalse(tome.getTagCompound().hasKey("stellartome:books"));
        assertEquals(2, TomeData.getBooks(tome).size());
    }

    @Test
    void addingBooksUsesUniqueNaturalKeys() {
        ItemStack tome = new ItemStack(ModItems.TOME);
        TomeData.addBooks(tome, List.of(new ItemStack(Items.WRITTEN_BOOK), new ItemStack(Items.WRITABLE_BOOK)));
        assertEquals(List.of("minecraft", "minecraft1"), List.copyOf(TomeData.getBookMap(tome).keySet()));
    }

    @Test
    void morphAndRevertRoundTrip() throws Exception {
        ItemStack tome = tomeWith(String.format(SCRIPT, "stellartome"));
        NBTTagCompound name = new NBTTagCompound();
        name.setString("Name", "My Tome");
        tome.getTagCompound().setTag("display", name);

        ItemStack morphed = TomeData.morph(tome, "botania");
        assertEquals("minecraft:written_book", id(morphed));
        assertTrue(TomeData.isMorphed(morphed));
        NBTTagCompound tag = morphed.getTagCompound();
        assertTrue(tag.getBoolean(TomeData.TAG_MORPHING));
        assertEquals("botania", tag.getString(TomeData.TAG_DEFINED_MOD));
        assertEquals(2, tag.getCompoundTag(TomeData.TAG_DATA).getKeySet().size(), "the other books");
        assertEquals("Lexica", tag.getString("title"), "the book's own NBT is kept");

        ItemStack back = TomeData.revert(morphed);
        assertTrue(TomeData.isTome(back));
        assertEquals("My Tome", back.getDisplayName(), "the tome's own name comes back");
        Map<String, ItemStack> books = TomeData.getBookMap(back);
        assertEquals(List.of("botania", "cookingforblockheads", "rftools1"), List.copyOf(books.keySet()));
        ItemStack lexica = books.get("botania");
        assertFalse(lexica.getTagCompound().hasKey(TomeData.TAG_MORPHING));
        assertFalse(lexica.getTagCompound().hasKey(TomeData.TAG_DATA));
        assertFalse(lexica.hasDisplayName(), "the 'Stellar Tome (...)' name is gone");
    }

    @Test
    void morphingAnotherBookFromATurnedTomeSwitches() throws Exception {
        ItemStack morphed = TomeData.morph(tomeWith(String.format(SCRIPT, "stellartome")), "botania");
        ItemStack other = TomeData.morph(morphed, "rftools1");
        assertEquals("minecraft:writable_book", id(other));
        assertEquals(List.of("botania", "cookingforblockheads"),
                List.copyOf(other.getTagCompound().getCompoundTag(TomeData.TAG_DATA).getKeySet().stream()
                        .sorted().toList()));
    }

    @Test
    void bookWithOwnCustomNameKeepsIt() {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        book.setStackDisplayName("Notes");
        ItemStack tome = new ItemStack(ModItems.TOME);
        TomeData.addBooks(tome, List.of(book));
        ItemStack back = TomeData.revert(TomeData.morph(tome, "minecraft"));
        assertEquals("Notes", TomeData.getBookMap(back).get("minecraft").getDisplayName());
    }

    @Test
    void takenOutBooksLoseTheKeyTag() throws Exception {
        ItemStack book = TomeData.getBookMap(tomeWith(String.format(SCRIPT, "stellartome"))).get("rftools1");
        ItemStack out = TomeData.takeOut(book);
        assertFalse(out.hasTagCompound(), "nothing but the key tag was on it");
    }

    @Test
    void turnedAkashicTomeConvertsWithKeys() throws Exception {
        ItemStack turned = new ItemStack(Items.WRITTEN_BOOK);
        turned.setTagCompound(JsonToNBT.getTagFromJson("{\"akashictome:is_morphing\": 1b,"
                + " \"akashictome:definedMod\": \"botania\", title: \"Lexica\", author: \"V\","
                + " display: {Name: \"Akashic Tome (Lexica)\"},"
                + " \"akashictome:data\": {extrautils2: {id: \"minecraft:writable_book\", Count: 1b, Damage: 0s}}}"));
        assertTrue(AkashicCompat.isAkashicStack(turned));
        Map<String, ItemStack> books = AkashicCompat.extractBookMap(turned);
        assertEquals(List.of("botania", "extrautils2"), List.copyOf(books.keySet()));
        ItemStack lexica = books.get("botania");
        assertNotNull(lexica);
        assertFalse(lexica.hasDisplayName(), "the tome's name for it is removed");
        assertEquals("Lexica", lexica.getTagCompound().getString("title"));
    }
}
