package stellartome.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import stellartome.ItemTome;
import stellartome.TomeData;
import stellartome.core.BookRules;

/** The two recipes whose result depends on what's in the grid. No result where a book would be in the tome twice. */
public abstract class TomeRecipe implements IRecipe {
    abstract ItemStack craft(List<ItemStack> stacks);

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return getCraftingResult(grid) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            if (grid.getStackInSlot(i) != null) {
                stacks.add(grid.getStackInSlot(i));
            }
        }
        return craft(stacks);
    }

    @Override
    public int getRecipeSize() {
        return 9;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }

    /** Tome + books = the tome with those books added. */
    public static final class Attach extends TomeRecipe {
        @Override
        ItemStack craft(List<ItemStack> stacks) {
            ItemStack tome = null;
            List<ItemStack> added = new ArrayList<>();
            for (ItemStack stack : stacks) {
                if (TomeData.isTome(stack)) {
                    if (tome != null) {
                        return null;
                    }
                    tome = stack;
                } else if (TomeData.canStore(stack)) {
                    added.add(TomeData.one(stack));
                } else {
                    return null;
                }
            }
            if (tome == null || added.isEmpty()) {
                return null;
            }
            Map<String, ItemStack> books = TomeData.books(tome);
            if (BookRules.anyDuplicate(TomeData.identities(books.values()), TomeData.identities(added))) {
                return null;
            }
            added.forEach(book -> TomeData.put(books, null, book));
            ItemStack result = TomeData.one(tome);
            TomeData.setBooks(result, books);
            return result;
        }
    }

    /** An Akashic Tome = a tome with its books; with a tome next to it, the books are added to that one. */
    public static final class Convert extends TomeRecipe {
        @Override
        ItemStack craft(List<ItemStack> stacks) {
            ItemStack akashic = null;
            ItemStack tome = null;
            for (ItemStack stack : stacks) {
                if (akashic == null && TomeData.isAkashic(stack)) {
                    akashic = stack;
                } else if (tome == null && TomeData.isTome(stack)) {
                    tome = stack;
                } else {
                    return null;
                }
            }
            if (akashic == null) {
                return null;
            }
            Map<String, ItemStack> converted = TomeData.akashicBooks(akashic);
            ItemStack result = tome == null ? new ItemStack(ItemTome.INSTANCE) : TomeData.one(tome);
            Map<String, ItemStack> books = TomeData.books(result);
            if (tome != null && BookRules.anyDuplicate(TomeData.identities(books.values()),
                    TomeData.identities(converted.values()))) {
                return null;
            }
            converted.forEach((key, book) -> TomeData.put(books, key, book));
            TomeData.setBooks(result, books);
            return result;
        }
    }
}
