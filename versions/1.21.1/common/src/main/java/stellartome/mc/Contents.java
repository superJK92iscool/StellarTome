package stellartome.mc;

import net.minecraft.core.registries.Registries;

/** Everything the mod registers: Minecraft 1.21.1. */
public final class Contents {
    private Contents() {
    }

    public static void register(Registrar registrar) {
        registrar.register(Registries.DATA_COMPONENT_TYPE, "books", () -> TomeStacks.BOOKS);
        registrar.register(Registries.DATA_COMPONENT_TYPE, "turned", () -> TomeStacks.TURNED);
        registrar.register(Registries.ITEM, "tome", () -> ModernTome.tome = new TomeItem());
        registrar.register(Registries.RECIPE_SERIALIZER, "attach_books", () -> TomeRecipe.ATTACH);
        registrar.register(Registries.RECIPE_SERIALIZER, "convert_akashic_tome", () -> TomeRecipe.CONVERT);
        registrar.register(Registries.RECIPE_SERIALIZER, "craft_tome", () -> TomeRecipe.CRAFT);
    }
}
