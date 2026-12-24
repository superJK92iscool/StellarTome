package stellartome.mc;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import java.io.IOException;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import stellartome.ItemTome;
import stellartome.StellarTome;
import stellartome.TomeData;
import stellartome.client.LegacyClient;
import stellartome.core.SettingsFile;
import stellartome.core.TomeSettings;
import stellartome.network.ActionMessage;
import stellartome.recipe.TomeRecipe;

/** Minecraft 1.7.10 (GTNH). Called by {@code stellartome.boot.LegacyForgeBoot}. */
public final class Entry {
    private Entry() {
    }

    public static void preInit(Object[] args) {
        try {
            SettingsFile.loadAndSave(Loader.instance().getConfigDir().toPath().resolve("stellartome.cfg"));
        } catch (IOException e) {
            StellarTome.LOG.warn("Could not read or write the settings file", e);
        }
        ItemTome.INSTANCE = new ItemTome();
        GameRegistry.registerItem(ItemTome.INSTANCE, "tome");
        ActionMessage.init();
        Events events = new Events();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
        if (FMLCommonHandler.instance().getSide().isClient()) {
            LegacyClient.preInit();
        }
    }

    public static void postInit(Object[] args) {
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ItemTome.INSTANCE), Items.book, Blocks.bookshelf));
        // Modded bookshelves, where a mod registered them under this name.
        if (!OreDictionary.getOres("bookshelf").isEmpty()) {
            GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ItemTome.INSTANCE), Items.book, "bookshelf"));
        }
        RecipeSorter.register("stellartome:attach_books", TomeRecipe.Attach.class, RecipeSorter.Category.SHAPELESS,
                "after:minecraft:shapeless");
        RecipeSorter.register("stellartome:convert_akashic_tome", TomeRecipe.Convert.class,
                RecipeSorter.Category.SHAPELESS, "after:minecraft:shapeless");
        GameRegistry.addRecipe(new TomeRecipe.Attach());
        GameRegistry.addRecipe(new TomeRecipe.Convert());
        if (FMLCommonHandler.instance().getSide().isClient()) {
            LegacyClient.postInit();
        }
    }

    /** Handlers for both sides. */
    public static final class Events {
        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                ActionMessage.runPending();
            }
        }

        @SubscribeEvent
        public void onToss(ItemTossEvent event) {
            ItemStack stack = event.entityItem.getEntityItem();
            if (TomeSettings.revertOnDrop && TomeData.isTurned(stack)) {
                event.entityItem.setEntityItemStack(TomeData.revert(stack));
            }
        }
    }
}
