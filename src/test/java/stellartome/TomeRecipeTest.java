package stellartome;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The tome's recipe file loads in Forge and takes vanilla and ore dictionary bookshelves. */
class TomeRecipeTest {
    @BeforeAll
    static void setUp() {
        Bootstrap.register();
    }

    @Test
    void takesVanillaAndOreDictionaryBookshelves() throws Exception {
        JsonArray ingredients;
        try (Reader reader = new InputStreamReader(
                TomeRecipeTest.class.getResourceAsStream("/assets/stellartome/recipes/tome.json"),
                StandardCharsets.UTF_8)) {
            ingredients = new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("ingredients");
        }
        Ingredient shelf = CraftingHelper.getIngredient(ingredients.get(1), new JsonContext("stellartome"));
        // Stands in for a modded bookshelf.
        ItemStack modded = new ItemStack(Blocks.LAPIS_BLOCK);
        assertTrue(shelf.apply(new ItemStack(Blocks.BOOKSHELF)));
        assertFalse(shelf.apply(modded));
        OreDictionary.registerOre("bookshelf", modded);
        assertTrue(shelf.apply(modded));
    }
}
