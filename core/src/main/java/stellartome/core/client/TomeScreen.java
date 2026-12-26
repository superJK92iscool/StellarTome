package stellartome.core.client;

import dev.sixik.unigui.api.math.MutableRect;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.render.SimpleTextureHandle;
import dev.sixik.unigui.api.render.TextureHandle;
import dev.sixik.unigui.api.screen.UniScreen;
import dev.sixik.unigui.widgets.display.CanvasWidget;
import dev.sixik.unigui.widgets.interaction.SearchField;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import stellartome.core.TomeAction;

/**
 * The tome's book picker, built with UniGUI: a starfield backdrop, a title bar with a search field, and a grid of the
 * books in the tome. Its add button opens a second screen with a backdrop of its own, listing what the player carries
 * that can be put into the tome. The same on every Minecraft version.
 */
final class TomeScreen {
    /** Size of both backgrounds, used to crop them to the screen without stretching. */
    private static final int BG_WIDTH = 1536;
    private static final int BG_HEIGHT = 1024;
    private static final TextureHandle BACKGROUND =
            new SimpleTextureHandle("stellartome:textures/gui/background.png", BG_WIDTH, BG_HEIGHT);
    /** For the screen that adds books. A copy of the other one, to be replaced on its own. */
    private static final TextureHandle ADD_BACKGROUND =
            new SimpleTextureHandle("stellartome:textures/gui/add_background.png", BG_WIDTH, BG_HEIGHT);

    private static final int PANEL = 0x7008051A;
    private static final int PANEL_BORDER = 0xA0B49CFF;
    private static final int PANEL_GLOW = 0x30B49CFF;
    private static final int TITLE = 0xFFF4EEFF;
    private static final int MUTED = 0xFFB3A6D6;
    private static final int HEADER_HEIGHT = 26;
    private static final int FOOTER_HEIGHT = 16;

    private static TomeScreen current;

    private final ClientPlatform platform = TomeClient.platform();
    private final boolean offHand;
    /** The screen that lists the player's items to put into the tome, instead of its books. */
    private final boolean adding;
    private final RootPanel root;
    private final BookGridWidget grid;
    private final SearchField search;
    private final ButtonWidget modeButton;
    private UniScreen screen;
    private String query = "";
    private Object shown;
    private Set<String> shownAddable = Set.of();
    private int bookCount;

    private TomeScreen(boolean offHand, boolean adding) {
        this.offHand = offHand;
        this.adding = adding;
        grid = new BookGridWidget(this::onBookClicked);
        search = new SearchField();
        search.placeholder(platform.translate("stellartome.gui.search"));
        search.onSearchChanged(e -> {
            query = e.newQuery() == null ? "" : e.newQuery().trim().toLowerCase(Locale.ROOT);
            refresh(true);
        });
        modeButton = new ButtonWidget(() -> open(offHand, !adding));
        modeButton.label(platform.translate(adding ? "stellartome.gui.back" : "stellartome.gui.add"));
        root = new RootPanel();
        root.addChild(grid);
        root.addChild(search);
        root.addChild(modeButton);
        root.addChild(root.tooltip);
    }

    static void open(boolean offHand) {
        open(offHand, false);
    }

    private static void open(boolean offHand, boolean adding) {
        TomeScreen tome = new TomeScreen(offHand, adding);
        tome.refresh(true);
        tome.screen = new UniScreen(tome.platform.translate(tome.titleKey()), tome.root)
                .scaleWithGameGui(true)
                .pauseGame(false)
                .onClose(() -> {
                    if (current == tome) {
                        current = null;
                    }
                });
        current = tome;
        tome.screen.openGui();
    }

    private String titleKey() {
        return adding ? "stellartome.gui.add_title" : "stellartome.gui.title";
    }

    /** Keeps the screen in sync with the held tome and closes it when the tome is gone. */
    static void tick() {
        TomeScreen s = current;
        if (s == null) {
            return;
        }
        Object held = s.platform.held(s.offHand);
        if (held == null || !s.platform.isTome(held)) {
            s.screen.closeGui();
            return;
        }
        s.refresh(false);
    }

    /** Rebuilds the grid when the held tome or the items to add changed (or {@code force}). */
    private void refresh(boolean force) {
        Object tome = platform.held(offHand);
        if (tome == null) {
            return;
        }
        Map<String, Object> addable = adding ? platform.addable(tome) : Map.of();
        if (!force && shown != null && platform.same(shown, tome) && shownAddable.equals(addable.keySet())) {
            return;
        }
        shown = platform.copy(tome);
        shownAddable = Set.copyOf(addable.keySet());

        Map<String, Object> books = platform.books(tome);
        bookCount = books.size();
        List<BookGridWidget.Entry> entries = new ArrayList<>();
        for (Map.Entry<String, Object> book : (adding ? addable : books).entrySet()) {
            String name = platform.name(book.getValue());
            if (query.isEmpty() || name.toLowerCase(Locale.ROOT).contains(query)
                    || platform.modNameOf(book.getValue()).toLowerCase(Locale.ROOT).contains(query)) {
                entries.add(new BookGridWidget.Entry(book.getValue(), name, book.getKey()));
            }
        }
        entries.sort(Comparator.comparing(BookGridWidget.Entry::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BookGridWidget.Entry::key));
        if (adding && addable.isEmpty()) {
            grid.setEntries(entries, platform.translate("stellartome.gui.nothing_to_add"),
                    platform.translate("stellartome.gui.nothing_to_add2"));
        } else if (!adding && books.isEmpty()) {
            grid.setEntries(entries, platform.translate("stellartome.gui.empty"),
                    platform.translate("stellartome.gui.empty2"));
        } else {
            grid.setEntries(entries, platform.translate("stellartome.gui.no_results"), "");
        }
    }

    private void onBookClicked(BookGridWidget.Entry entry, boolean shift) {
        if (adding) {
            platform.send(TomeAction.ADD, offHand, entry.key());
            return;
        }
        platform.send(shift ? TomeAction.EXTRACT : TomeAction.MORPH, offHand, entry.key());
        if (!shift) {
            screen.closeGui();
        }
    }

    /** Root of the widget tree: places the widgets and draws the backdrop, panel, title and tooltip. */
    private final class RootPanel extends DrawnWidget {
        private final MutableRect panel = new MutableRect();
        /** Added after all other widgets, to be drawn over them. */
        private final CanvasWidget tooltip = canvas(this::drawTooltip);

        @Override
        public void arrange(RectView bounds) {
            super.arrange(bounds);
            arrangeCanvas(tooltip, bounds);
            float w = Math.min(380, bounds.width() - 24);
            float h = Math.min(270, bounds.height() - 24);
            float x = bounds.x() + (bounds.width() - w) / 2f;
            float y = bounds.y() + (bounds.height() - h) / 2f;
            panel.set(x, y, w, h);

            float searchW = Math.min(120, w * 0.4f);
            search.arrange(new MutableRect(x + w - searchW - 8, y + 6, searchW, 14));
            modeButton.arrange(new MutableRect(x + w - searchW - 8 - 44, y + 6, 40, 14));
            grid.arrange(new MutableRect(x + 8, y + HEADER_HEIGHT + 2, w - 13,
                    Math.max(10, h - HEADER_HEIGHT - FOOTER_HEIGHT - 4)));
        }

        private void drawTooltip(RenderContext context) {
            BookGridWidget.Entry hovered = grid.hoveredEntry();
            if (hovered != null) {
                RectView b = layoutBounds();
                platform.drawTooltip(context, hovered.stack(), grid.mouseX(), grid.mouseY(), b.width(), b.height());
            }
        }

        @Override
        protected void draw(RenderContext ctx) {
            RectView b = layoutBounds();
            // Cover the screen with the starfield, cropping instead of stretching.
            float screenAspect = b.width() / Math.max(1f, b.height());
            float imageAspect = (float) BG_WIDTH / BG_HEIGHT;
            float u0 = 0, v0 = 0, u1 = 1, v1 = 1;
            if (screenAspect > imageAspect) {
                float visible = imageAspect / screenAspect;
                v0 = (1 - visible) / 2f;
                v1 = v0 + visible;
            } else {
                float visible = screenAspect / imageAspect;
                u0 = (1 - visible) / 2f;
                u1 = u0 + visible;
            }
            Gfx.texture(ctx, adding ? ADD_BACKGROUND : BACKGROUND, b.x(), b.y(), b.width(), b.height(), u0, v0, u1, v1);
            Gfx.fill(ctx, b.x(), b.y(), b.width(), b.height(), 0x48000000);

            float x = panel.x(), y = panel.y(), w = panel.width(), h = panel.height();
            Gfx.border(ctx, x - 2, y - 2, w + 4, h + 4, PANEL_GLOW);
            Gfx.fill(ctx, x, y, w, h, PANEL);
            Gfx.border(ctx, x, y, w, h, PANEL_BORDER);
            Gfx.fill(ctx, x + 6, y + HEADER_HEIGHT - 2, w - 12, 1, 0x60B49CFF);
            Gfx.fill(ctx, x + 6, y + h - FOOTER_HEIGHT, w - 12, 1, 0x40B49CFF);

            String title = platform.translate(titleKey());
            Gfx.text(ctx, title, x + 9, y + 9, 1f, TITLE, true);
            String count = platform.translate("stellartome.gui.count", bookCount);
            float countX = x + 9 + Gfx.width(ctx, title) + 8;
            if (!adding && countX + Gfx.width(ctx, count) < modeButton.layoutBounds().x() - 4) {
                Gfx.text(ctx, count, countX, y + 9, 1f, MUTED, true);
            }

            String hint = platform.translate(adding ? "stellartome.gui.add_hint" : "stellartome.gui.hint");
            float scale = Math.min(1f, Math.max(0.6f, (w - 12) / Math.max(1f, Gfx.width(ctx, hint))));
            hint = Gfx.trim(ctx, hint, (w - 12) / scale, "...");
            Gfx.text(ctx, hint, x + (w - Gfx.width(ctx, hint) * scale) / 2f,
                    y + h - FOOTER_HEIGHT + 8 - Gfx.LINE_HEIGHT * scale / 2f, scale, MUTED, false);
        }
    }
}
