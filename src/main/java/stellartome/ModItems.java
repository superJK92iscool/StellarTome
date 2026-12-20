package stellartome;

import stellartome.recipe.AkashicConversionRecipe;
import stellartome.recipe.AttachRecipe;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = StellarTome.MOD_ID)
public final class ModItems {
    public static ItemTome TOME;

    private ModItems() {
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        TOME = new ItemTome();
        event.getRegistry().register(TOME);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        event.getRegistry().register(new AttachRecipe().setRegistryName(
                new ResourceLocation(StellarTome.MOD_ID, "attach_books")));
        event.getRegistry().register(new AkashicConversionRecipe().setRegistryName(
                new ResourceLocation(StellarTome.MOD_ID, "convert_akashic_tome")));
    }
}
