package stellartome.mc;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.NonNullList;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** The two recipes whose result depends on what's in the grid: adding books, and converting Akashic and Eccentric Tomes. */
final class TomeRecipe extends CustomRecipe {
    private static final TomeRecipe ATTACH_RECIPE = new TomeRecipe(true);
    private static final TomeRecipe CONVERT_RECIPE = new TomeRecipe(false);
    static final RecipeSerializer<TomeRecipe> ATTACH = new RecipeSerializer<>(
            MapCodec.unit(ATTACH_RECIPE), StreamCodec.unit(ATTACH_RECIPE));
    static final RecipeSerializer<TomeRecipe> CONVERT = new RecipeSerializer<>(
            MapCodec.unit(CONVERT_RECIPE), StreamCodec.unit(CONVERT_RECIPE));
    /**
     * A normal shapeless recipe, written once per recipe format in one file: 1.21.1 and 26.x read recipes from the
     * same folder but write ingredients differently.
     */
    static final RecipeSerializer<ShapelessRecipe> CRAFT = new RecipeSerializer<>(
            ShapelessRecipe.SERIALIZER.codec().codec().fieldOf("26"), ShapelessRecipe.SERIALIZER.streamCodec());

    private final boolean attach;
    private final Function<List<ItemStack>, ItemStack> craft;

    private TomeRecipe(boolean attach) {
        this.attach = attach;
        craft = attach ? ModernTome::attach : ModernTome::convert;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        TomeStacks.registries = level.registryAccess();
        return !craft.apply(grid.items()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput grid) {
        return craft.apply(grid.items());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput grid) {
        return NonNullList.withSize(grid.size(), ItemStack.EMPTY);
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return attach ? ATTACH : CONVERT;
    }
}
