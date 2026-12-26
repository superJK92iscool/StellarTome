package stellartome.core.client;

import dev.sixik.unigui.api.event.Event;
import dev.sixik.unigui.api.event.PointerExitedEvent;
import dev.sixik.unigui.api.event.PointerMovedEvent;
import dev.sixik.unigui.api.event.PointerPressedEvent;
import dev.sixik.unigui.api.input.PointerButton;
import dev.sixik.unigui.api.layout.LayoutContext;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;

/** A small text button in the style of the book cards. */
final class ButtonWidget extends DrawnWidget {
    private final Runnable onClick;
    private String label = "";
    private boolean hovered;

    ButtonWidget(Runnable onClick) {
        this.onClick = onClick;
    }

    void label(String text) {
        label = text;
    }

    @Override
    public void measure(LayoutContext context) {
        setDesiredSize(context.availableWidth(), context.availableHeight());
    }

    @Override
    protected void draw(RenderContext ctx) {
        RectView b = layoutBounds();
        Gfx.fill(ctx, b.x(), b.y(), b.width(), b.height(), hovered ? 0x80523FA0 : 0x50120C2A);
        Gfx.border(ctx, b.x(), b.y(), b.width(), b.height(), hovered ? 0xFFD9CCFF : 0x80B49CFF);
        String text = Gfx.trim(ctx, label, b.width() - 4, "");
        Gfx.text(ctx, text, b.x() + (b.width() - Gfx.width(ctx, text)) / 2f, b.y() + (b.height() - 8) / 2f, 1f,
                0xFFF1EAFF, true);
    }

    @Override
    public void handle(Event event) {
        super.handle(event);
        if (event instanceof PointerMovedEvent moved) {
            hovered = layoutBounds().contains(moved.rootX(), moved.rootY());
        } else if (event instanceof PointerExitedEvent) {
            hovered = false;
        } else if (event instanceof PointerPressedEvent pressed && isSelf(pressed.target())
                && pressed.button() == PointerButton.PRIMARY) {
            TomeClient.platform().clickSound();
            onClick.run();
            pressed.cancel();
        }
    }
}
