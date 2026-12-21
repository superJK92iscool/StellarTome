package stellartome.client;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;

/**
 * A scrollable grid of book cards: icon and name. Clicking a card calls the click handler with the book's index in
 * the tome and whether Shift was held.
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

    /** A book shown in the grid and the key it is stored under in the tome. */
    record Entry(ItemStack stack, String key) {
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
        float w = layoutBounds().width();
        return Math.max(1, (int) ((w + GAP) / (CARD_MIN_WIDTH + GAP)));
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
        RectView b = layoutBounds();
        if (Float.isNaN(mouseX) || !b.contains(mouseX, mouseY)) {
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
            context.custom(backend -> draw());
        } finally {
            context.popClip();
        }
    }

    private void draw() {
        RectView b = layoutBounds();
        scrollY = Math.max(0, Math.min(scrollY, maxScroll()));
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;

        if (entries.isEmpty()) {
            float cy = b.y() + b.height() / 2f - 10;
            Gfx.text(emptyLine1, b.x() + (b.width() - font.getStringWidth(emptyLine1)) / 2f, cy, NAME, true);
            String line2 = font.trimStringToWidth(emptyLine2, (int) b.width());
            Gfx.text(line2, b.x() + (b.width() - font.getStringWidth(line2)) / 2f, cy + 12, MUTED, true);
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
            Gfx.fillRect(x, y, cw, CARD_HEIGHT, hover ? CARD_HOVER : CARD);
            Gfx.border(x, y, cw, CARD_HEIGHT, hover ? CARD_HOVER_BORDER : CARD_BORDER);
            Gfx.item(entry.stack(), x + 3, y + 3);

            String name = entry.stack().getDisplayName();
            int available = (int) (cw - 26);
            if (font.getStringWidth(name) > available) {
                name = font.trimStringToWidth(name, Math.max(0, available - font.getStringWidth("..."))) + "...";
            }
            Gfx.text(name, x + 22, y + 7, NAME, true);
        }

        // Scrollbar
        float max = maxScroll();
        if (max > 0) {
            float trackX = b.right() - 3;
            Gfx.fillRect(trackX, b.y(), 2, b.height(), 0x40FFFFFF);
            float thumbH = Math.max(12, b.height() * b.height() / contentHeight());
            float thumbY = b.y() + (b.height() - thumbH) * (scrollY / max);
            Gfx.fillRect(trackX, thumbY, 2, thumbH, 0xFFD9CCFF);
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
                Minecraft.getMinecraft().getSoundHandler().playSound(
                        PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                onClick.accept(entry, GuiScreen.isShiftKeyDown());
                pressed.cancel();
            }
        } else if (event instanceof ScrollEvent scroll && scroll.target() == this) {
            scrollY = Math.max(0, Math.min(scrollY - scroll.deltaY() * (CARD_HEIGHT + GAP), maxScroll()));
            scroll.cancel();
        }
    }
}
