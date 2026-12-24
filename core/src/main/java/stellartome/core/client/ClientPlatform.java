package stellartome.core.client;

import dev.sixik.unigui.api.render.RenderContext;
import java.util.List;
import java.util.Map;
import java.util.Set;
import stellartome.core.TomeAction;
import stellartome.core.WikiLinks;

/**
 * What the shared client code needs from the running Minecraft version. Stacks are that version's own item stacks,
 * passed around as plain objects.
 */
public interface ClientPlatform extends WikiLinks.Translator {
    /** The block under the crosshair: its mod id ({@code minecraft} for vanilla) and display name. */
    record Target(String mod, String blockName) {
    }

    /** The stack in a hand, or null if it's empty or there is no player. */
    Object held(boolean offHand);

    /** A tome that isn't turned into a book. */
    boolean isTome(Object stack);

    /** A tome that is currently turned into one of its books. */
    boolean isTurned(Object stack);

    /** The key of the book a turned tome currently is. */
    String turnedKey(Object stack);

    /** The books in a tome (or the other books of a turned one) by key. */
    Map<String, Object> books(Object stack);

    /** What the player carries that can be put into the tome, by {@link stellartome.core.BookRules#slotKey}. */
    Map<String, Object> addable(Object tome);

    /** The mods a book counts as being for. */
    Set<String> modsOf(String key, Object book);

    String name(Object stack);

    /** The display name of the mod a book belongs to. */
    String modNameOf(Object stack);

    /** The display name of a mod, or its id if it isn't installed. */
    String modName(String modId);

    /** An independent copy, to notice later changes with {@link #same}. */
    Object copy(Object stack);

    boolean same(Object a, Object b);

    /** Draws a 16x16 item icon. */
    void drawItem(RenderContext context, Object stack, float x, float y);

    /** Draws the item's normal tooltip. */
    void drawTooltip(RenderContext context, Object stack, float mouseX, float mouseY, float width, float height);

    boolean shiftDown();

    void clickSound();

    void send(TomeAction action, boolean offHand, String key);

    void chat(List<List<WikiLinks.Part>> lines);

    /** The block under the crosshair, or null. */
    Target target();

    /** In a world, no screen open and the HUD not hidden. */
    boolean showHud();
}
