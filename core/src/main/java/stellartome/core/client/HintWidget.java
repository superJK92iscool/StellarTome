package stellartome.core.client;

import dev.sixik.unigui.api.layout.LayoutContext;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.impl.widget.WidgetBase;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import stellartome.core.BookRules;
import stellartome.core.TomeSettings;
import stellartome.core.WikiLinks;

/**
 * The hint next to the crosshair while holding the tome and looking at a block: the icon of the book a sneak +
 * right-click switches to, or the name of the wiki it links to.
 */
public final class HintWidget extends WidgetBase {
    private static final float SCALE = 0.75f;
    private boolean loggedError;

    public HintWidget() {
        renderCachingEnabled(false);
    }

    @Override
    public void measure(LayoutContext context) {
        setDesiredSize(context.availableWidth(), context.availableHeight());
    }

    @Override
    public void render(RenderContext context) {
        try {
            draw(context);
        } catch (RuntimeException e) {
            // Never take the game down because of a hint; log it once.
            if (!loggedError) {
                loggedError = true;
                LogManager.getLogger("Stellar Tome").error("The crosshair hint failed to draw", e);
            }
        }
    }

    private void draw(RenderContext ctx) {
        ClientPlatform platform = TomeClient.platform();
        if (platform == null || !TomeSettings.blockLookup || !TomeSettings.blockLookupHint || !platform.showHud()) {
            return;
        }
        Object held = heldTome(platform);
        ClientPlatform.Target target = held == null ? null : platform.target();
        if (target == null) {
            return;
        }
        RectView b = layoutBounds();
        float x = b.x() + b.width() / 2f + 8;
        float y = b.y() + b.height() / 2f + 4;

        String mod = "minecraft".equals(target.mod()) ? null : BookRules.canonical(target.mod());
        if (mod != null) {
            String key = TomeClient.bookFor(held, mod);
            if (key != null) {
                Map<String, Object> books = platform.books(held);
                platform.drawItem(ctx, books.get(key), x, y);
                Gfx.text(ctx, platform.translate("stellartome.hud.hint"), x + 18, y + 4, SCALE, 0xFFE6DCFF, true);
                return;
            }
        }
        if (!platform.isTome(held)) {
            return; // a turned tome leaves the click to the book
        }
        String wiki = WikiLinks.firstLinkName(mod, mod == null ? "Minecraft" : platform.modName(mod), platform);
        if (wiki == null) {
            return;
        }
        String prefix = platform.translate("stellartome.hud.wiki", "");
        float prefixWidth = Gfx.width(ctx, prefix) * SCALE;
        float width = prefixWidth + Gfx.width(ctx, wiki) * SCALE;
        float height = Gfx.LINE_HEIGHT * SCALE;
        Gfx.fill(ctx, x - 2, y + 2, width + 5, height + 4, 0x90100A24);
        Gfx.border(ctx, x - 2, y + 2, width + 5, height + 4, 0x80B49CFF);
        Gfx.text(ctx, prefix, x + 1, y + 4, SCALE, 0xFFE6DCFF, true);
        Gfx.text(ctx, wiki, x + 1 + prefixWidth, y + 4, SCALE, 0xFF7FE0FF, true);
    }

    private static Object heldTome(ClientPlatform platform) {
        for (int hand = 0; hand < 2; hand++) {
            Object stack = platform.held(hand == 1);
            if (stack != null && (platform.isTome(stack) || platform.isTurned(stack))) {
                return stack;
            }
        }
        return null;
    }
}
