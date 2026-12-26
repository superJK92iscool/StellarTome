package stellartome.core.client;

import dev.sixik.unigui.api.math.MutableRect;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.widget.Widget;
import dev.sixik.unigui.widgets.containers.PanelWidget;
import dev.sixik.unigui.widgets.display.CanvasWidget;

/**
 * A widget that draws itself. UniGUI 1.8 widgets do that by overriding {@code render}, which is final from 1.9 on, so
 * this draws through a canvas instead: that is the same in both. The canvas only covers one pixel (what it draws isn't
 * clipped to it), so the pointer finds this widget and not the canvas.
 */
abstract class DrawnWidget extends PanelWidget {
    private final CanvasWidget canvas = canvas(this::draw);

    DrawnWidget() {
        renderCachingEnabled(false);
        addChild(canvas);
    }

    static CanvasWidget canvas(java.util.function.Consumer<RenderContext> draw) {
        CanvasWidget canvas = new CanvasWidget().onDraw(draw::accept);
        canvas.renderCachingEnabled(false);
        return canvas;
    }

    /** Draws this widget, below any other children it has. */
    protected abstract void draw(RenderContext context);

    @Override
    public void arrange(RectView bounds) {
        super.arrange(bounds);
        arrangeCanvas(canvas, bounds);
    }

    static void arrangeCanvas(CanvasWidget canvas, RectView bounds) {
        canvas.arrange(new MutableRect(bounds.x(), bounds.y(), 1, 1));
    }

    /** Whether an event's target is this widget. */
    final boolean isSelf(Widget target) {
        return target == this || target == canvas;
    }
}
