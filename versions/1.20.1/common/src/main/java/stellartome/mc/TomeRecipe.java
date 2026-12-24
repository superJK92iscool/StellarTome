package stellartome.mc;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/** The two recipes whose result depends on what's in the grid: adding books, and converting Akashic and Eccentric Tomes. */
final class TomeRecipe extends CustomRecipe {
    static final RecipeSerializer<TomeRecipe> ATTACH = new SimpleCraftingRecipeSerializer<>(
            (id, category) -> new TomeRecipe(id, category, true));
    static final RecipeSerializer<TomeRecipe> CONVERT = new SimpleCraftingRecipeSerializer<>(
            (id, category) -> new TomeRecipe(id, category, false));

    private final boolean attach;
    private final Function<List<ItemStack>, ItemStack> craft;

    private TomeRecipe(ResourceLocation id, CraftingBookCategory category, boolean attach) {
        super(id, category);
        this.attach = attach;
        craft = attach ? ModernTome::attach : ModernTome::convert;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return !craft.apply(grid.getItems()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        return craft.apply(grid.getItems());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
        return NonNullList.withSize(grid.getContainerSize(), ItemStack.EMPTY);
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
