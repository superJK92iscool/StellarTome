package stellartome.mc;

import net.minecraft.core.registries.Registries;

/** Everything the mod registers: Minecraft 1.20.1. */
public final class Contents {
    private Contents() {
    }

    public static void register(Registrar registrar) {
        registrar.register(Registries.ITEM, "tome", () -> ModernTome.tome = new TomeItem());
        registrar.register(Registries.RECIPE_SERIALIZER, "attach_books", () -> TomeRecipe.ATTACH);
        registrar.register(Registries.RECIPE_SERIALIZER, "convert_akashic_tome", () -> TomeRecipe.CONVERT);
    }
}
