package stellartome.recipe;

import stellartome.BookIdentity;
import stellartome.TomeData;
import java.util.List;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * Tome + one or more books (shapeless) = the tome with those books added. Refused if any of the books is already in
 * the tome or is in the grid twice (see {@link BookIdentity}).
 */
public class AttachRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return !getCraftingResult(inv).isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack tome = ItemStack.EMPTY;
        NonNullList<ItemStack> added = NonNullList.create();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (TomeData.isTome(stack) && !TomeData.isMorphed(stack)) {
                if (!tome.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                tome = stack;
            } else if (TomeData.canStore(stack)) {
                ItemStack book = stack.copy();
                book.setCount(1);
                added.add(book);
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (tome.isEmpty() || added.isEmpty()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> books = TomeData.getBooks(tome);
        if (BookIdentity.anyDuplicate(books, added)) {
            // A book that's already in the tome (or two copies of one book in the grid): no result.
            return ItemStack.EMPTY;
        }
        ItemStack result = tome.copy();
        result.setCount(1);
        books.addAll(added);
        TomeData.setBooks(result, books);
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        // The books go into the tome: nothing (not even a container item) is left behind.
        return NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
