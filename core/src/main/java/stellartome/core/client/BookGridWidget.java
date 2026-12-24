package stellartome.core.client;

import dev.sixik.unigui.api.event.Event;
import dev.sixik.unigui.api.event.PointerExitedEvent;
import dev.sixik.unigui.api.event.PointerMovedEvent;
import dev.sixik.unigui.api.event.PointerPressedEvent;
import dev.sixik.unigui.api.event.ScrollEvent;
import dev.sixik.unigui.api.input.PointerButton;
import dev.sixik.unigui.api.layout.LayoutContext;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.impl.widget.WidgetBase;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A scrollable grid of book cards: icon and name. Clicking a card calls the click handler with the book and whether
 * Shift was held.
 */
final class BookGridWidget extends WidgetBase {
    static final int CARD_HEIGHT = 22;
    private static final int CARD_MIN_WIDTH = 112;
    private static final int GAP = 4;

    private static final int CARD = 0x50120C2A;
    private static final int CARD_BORDER = 0x40B49CFF;
    private static final int CARD_HOVER = 0x80523FA0;
    private static final int CARD_HOVER_BORDER = 0xFFD9CCFF;
    private static final int NAME = 0xFFF1EAFF;
    private static final int MUTED = 0xFFB3A6D6;

    /** A book shown in the grid, its name, and the key it is stored under in the tome. */
    record Entry(Object stack, String name, String key) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private final BiConsumer<Entry, Boolean> onClick;
    private String emptyLine1 = "";
    private String emptyLine2 = "";
    private float scrollY;
    private float mouseX = Float.NaN;
    private float mouseY = Float.NaN;

    BookGridWidget(BiConsumer<Entry, Boolean> onClick) {
        this.onClick = onClick;
        renderCachingEnabled(false);
    }

    void setEntries(List<Entry> newEntries, String emptyLine1, String emptyLine2) {
        entries.clear();
        entries.addAll(newEntries);
        this.emptyLine1 = emptyLine1;
        this.emptyLine2 = emptyLine2;
        scrollY = Math.min(scrollY, maxScroll());
    }

    private int columns() {
        return Math.max(1, (int) ((layoutBounds().width() + GAP) / (CARD_MIN_WIDTH + GAP)));
    }

    private float cardWidth() {
        int cols = columns();
        return (layoutBounds().width() - 6 - GAP * (cols - 1)) / cols;
    }

    private float contentHeight() {
        int rows = (entries.size() + columns() - 1) / columns();
        return rows * (CARD_HEIGHT + GAP) - (rows > 0 ? GAP : 0);
    }

    private float maxScroll() {
        return Math.max(0, contentHeight() - layoutBounds().height());
    }

    private float cardX(int i) {
        return layoutBounds().x() + (i % columns()) * (cardWidth() + GAP);
    }

    private float cardY(int i) {
        return layoutBounds().y() + (i / columns()) * (CARD_HEIGHT + GAP) - scrollY;
    }

    Entry hoveredEntry() {
        if (Float.isNaN(mouseX) || !layoutBounds().contains(mouseX, mouseY)) {
            return null;
        }
        float cw = cardWidth();
        for (int i = 0; i < entries.size(); i++) {
            float x = cardX(i);
            float y = cardY(i);
            if (mouseX >= x && mouseX < x + cw && mouseY >= y && mouseY < y + CARD_HEIGHT) {
                return entries.get(i);
            }
        }
        return null;
    }

    float mouseX() {
        return mouseX;
    }

    float mouseY() {
        return mouseY;
    }

    @Override
    public void measure(LayoutContext context) {
        setDesiredSize(context.availableWidth(), context.availableHeight());
    }

    @Override
    public void render(RenderContext context) {
        RectView b = layoutBounds();
        context.pushClip(b.x(), b.y(), b.width(), b.height());
        try {
            draw(context, b);
        } finally {
            context.popClip();
        }
    }

    private void draw(RenderContext ctx, RectView b) {
        scrollY = Math.max(0, Math.min(scrollY, maxScroll()));
        if (entries.isEmpty()) {
            float cy = b.y() + b.height() / 2f - 10;
            Gfx.text(ctx, emptyLine1, b.x() + (b.width() - Gfx.width(ctx, emptyLine1)) / 2f, cy, 1f, NAME, true);
            String line2 = Gfx.trim(ctx, emptyLine2, b.width(), "...");
            Gfx.text(ctx, line2, b.x() + (b.width() - Gfx.width(ctx, line2)) / 2f, cy + 12, 1f, MUTED, true);
            return;
        }

        Entry hovered = hoveredEntry();
        float cw = cardWidth();
        for (int i = 0; i < entries.size(); i++) {
            float x = cardX(i);
            float y = cardY(i);
            if (y + CARD_HEIGHT < b.y() || y > b.bottom()) {
                continue;
            }
            Entry entry = entries.get(i);
            boolean hover = entry == hovered;
            Gfx.fill(ctx, x, y, cw, CARD_HEIGHT, hover ? CARD_HOVER : CARD);
            Gfx.border(ctx, x, y, cw, CARD_HEIGHT, hover ? CARD_HOVER_BORDER : CARD_BORDER);
            TomeClient.platform().drawItem(ctx, entry.stack(), x + 3, y + 3);
            Gfx.text(ctx, Gfx.trim(ctx, entry.name(), cw - 26, "..."), x + 22, y + 7, 1f, NAME, true);
        }

        float max = maxScroll();
        if (max > 0) {
            float trackX = b.right() - 3;
            Gfx.fill(ctx, trackX, b.y(), 2, b.height(), 0x40FFFFFF);
            float thumbH = Math.max(12, b.height() * b.height() / contentHeight());
            Gfx.fill(ctx, trackX, b.y() + (b.height() - thumbH) * (scrollY / max), 2, thumbH, 0xFFD9CCFF);
        }
    }

    @Override
    public void handle(Event event) {
        super.handle(event);
        if (event instanceof PointerMovedEvent moved) {
            mouseX = moved.rootX();
            mouseY = moved.rootY();
        } else if (event instanceof PointerExitedEvent) {
            mouseX = Float.NaN;
            mouseY = Float.NaN;
        } else if (event instanceof PointerPressedEvent pressed && pressed.target() == this) {
            if (pressed.button() != PointerButton.PRIMARY) {
                return;
            }
            mouseX = pressed.rootX();
            mouseY = pressed.rootY();
            Entry entry = hoveredEntry();
            if (entry != null) {
                TomeClient.platform().clickSound();
                onClick.accept(entry, TomeClient.platform().shiftDown());
                pressed.cancel();
            }
        } else if (event instanceof ScrollEvent scroll && scroll.target() == this) {
            scrollY = Math.max(0, Math.min(scrollY - scroll.deltaY() * (CARD_HEIGHT + GAP), maxScroll()));
            scroll.cancel();
        }
    }
}
