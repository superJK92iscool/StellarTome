package stellartome.core.client;

import java.util.Map;
import stellartome.core.BookRules;
import stellartome.core.WikiLinks;

/** Shared client entry points, called by each version's event handlers. */
public final class TomeClient {
    private static ClientPlatform platform;

    private TomeClient() {
    }

    public static void init(ClientPlatform clientPlatform) {
        platform = clientPlatform;
    }

    static ClientPlatform platform() {
        return platform;
    }

    /** Right-click with the tome. */
    public static void openScreen(boolean offHand) {
        TomeScreen.open(offHand);
    }

    /** End of every client tick. */
    public static void tick() {
        TomeScreen.tick();
    }

    /** Shows the guide links for a block in chat. {@code rawMod} is the namespace of the block's id. */
    public static void showLinks(String rawMod, String blockName) {
        String mod = "minecraft".equals(rawMod) ? null : BookRules.canonical(rawMod);
        platform.chat(WikiLinks.message(mod, mod == null ? "Minecraft" : platform.modName(mod), blockName, platform));
    }

    /** The key of the book a sneak + right-click on a block of {@code mod} switches to, or null. */
    static String bookFor(Object held, String mod) {
        if (platform.isTurned(held) && platform.modsOf(platform.turnedKey(held), held).contains(mod)) {
            return null;
        }
        Map<String, Object> books = platform.books(held);
        return BookRules.findBook(books, mod, platform::modsOf);
    }
}
