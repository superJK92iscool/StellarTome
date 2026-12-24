package stellartome.mc;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

import com.mojang.serialization.MapCodec;

/** The two recipes whose result depends on what's in the grid: adding books, and converting Akashic and Eccentric Tomes. */
final class TomeRecipe extends CustomRecipe {
    static final RecipeSerializer<TomeRecipe> ATTACH = new SimpleCraftingRecipeSerializer<>(
            category -> new TomeRecipe(category, true));
    static final RecipeSerializer<TomeRecipe> CONVERT = new SimpleCraftingRecipeSerializer<>(
            category -> new TomeRecipe(category, false));
    /**
     * A normal shapeless recipe, written once per recipe format in one file: 1.21.1 and 26.x read recipes from the
     * same folder but write ingredients differently.
     */
    static final RecipeSerializer<ShapelessRecipe> CRAFT = new RecipeSerializer<>() {
        @Override
        public MapCodec<ShapelessRecipe> codec() {
            return RecipeSerializer.SHAPELESS_RECIPE.codec().codec().fieldOf("1.21.1");
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec() {
            return RecipeSerializer.SHAPELESS_RECIPE.streamCodec();
        }
    };

    private final boolean attach;
    private final Function<List<ItemStack>, ItemStack> craft;

    private TomeRecipe(CraftingBookCategory category, boolean attach) {
        super(category);
        this.attach = attach;
        craft = attach ? ModernTome::attach : ModernTome::convert;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        TomeStacks.registries = level.registryAccess();
        return !craft.apply(grid.items()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
        TomeStacks.registries = registries;
        return craft.apply(grid.items());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput grid) {
        return NonNullList.withSize(grid.size(), ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= (attach ? 2 : 1);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return attach ? ATTACH : CONVERT;
    }
}
