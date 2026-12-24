package stellartome.recipe;

import stellartome.AkashicCompat;
import stellartome.BookIdentity;
import stellartome.TomeData;
import stellartome.core.BookRules;
import java.util.Map;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * Akashic Tome alone (shapeless) = a Stellar Tome holding all of its books. With a Stellar Tome next to it, the
 * books are added to that tome instead, unless one of them is already in it. Works with Akashic Tomes that are
 * currently turned into a book too.
 */
public class AkashicConversionRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return !getCraftingResult(inv).isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack akashic = ItemStack.EMPTY;
        ItemStack tome = ItemStack.EMPTY;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (AkashicCompat.isAkashicStack(stack)) {
                if (!akashic.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                akashic = stack;
            } else if (TomeData.isTome(stack) && !TomeData.isMorphed(stack)) {
                if (!tome.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                tome = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (akashic.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<String, ItemStack> akashicBooks = AkashicCompat.extractBookMap(akashic);
        if (tome.isEmpty()) {
            // Converting on its own never fails, so no Akashic Tome gets stuck. Books keep their keys.
            return TomeData.createTome(akashicBooks);
        }
        Map<String, ItemStack> books = TomeData.getBookMap(tome);
        if (BookIdentity.anyDuplicate(books.values(), akashicBooks.values())) {
            // Merging would hold a book twice: no result, so nothing gets lost.
            return ItemStack.EMPTY;
        }
        for (Map.Entry<String, ItemStack> entry : akashicBooks.entrySet()) {
            books.put(BookRules.uniqueKey(books.keySet(), entry.getKey()), entry.getValue());
        }
        ItemStack result = tome.copy();
        result.setCount(1);
        TomeData.setBookMap(result, books);
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        return NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 1;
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
