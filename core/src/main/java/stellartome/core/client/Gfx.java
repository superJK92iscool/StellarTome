package stellartome.core.client;

import dev.sixik.unigui.api.math.MutableColor;
import dev.sixik.unigui.api.math.Transform;
import dev.sixik.unigui.api.render.DrawPoint;
import dev.sixik.unigui.api.render.Paint;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.render.TextureHandle;

/** Small drawing helpers on top of UniGUI. Colours are ARGB. */
final class Gfx {
    static final float LINE_HEIGHT = 9f;

    private Gfx() {
    }

    static MutableColor color(int argb) {
        return MutableColor.rgba(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f,
                (argb >>> 24) / 255f);
    }

    static void fill(RenderContext ctx, float x, float y, float w, float h, int argb) {
        if (w > 0 && h > 0) {
            ctx.rectFilled(x, y, w, h, color(argb));
        }
    }

    static void border(RenderContext ctx, float x, float y, float w, float h, int argb) {
        fill(ctx, x, y, w, 1, argb);
        fill(ctx, x, y + h - 1, w, 1, argb);
        fill(ctx, x, y + 1, 1, h - 2, argb);
        fill(ctx, x + w - 1, y + 1, 1, h - 2, argb);
    }

    static void texture(RenderContext ctx, TextureHandle texture, float x, float y, float w, float h,
            float u0, float v0, float u1, float v1) {
        ctx.addImage(texture, x, y, w, h, new DrawPoint(u0, v0), new DrawPoint(u1, v1), color(0xFFFFFFFF));
    }

    static float width(RenderContext ctx, String text) {
        return ctx.backend().measureTextWidth(text);
    }

    static void text(RenderContext ctx, String text, float x, float y, float scale, int argb, boolean shadow) {
        if (text.isEmpty()) {
            return;
        }
        if (shadow) {
            int dark = (argb & 0xFF000000) | ((argb & 0xFCFCFC) >> 2);
            draw(ctx, text, x + scale, y + scale, scale, dark);
        }
        draw(ctx, text, x, y, scale, argb);
    }

    private static void draw(RenderContext ctx, String text, float x, float y, float scale, int argb) {
        float width = width(ctx, text) + 2;
        Paint paint = Paint.fill(color(argb));
        if (scale == 1f) {
            ctx.text(text, x, y, width, LINE_HEIGHT, paint);
            return;
        }
        Transform transform = new Transform();
        transform.scale().set(scale, scale);
        transform.pivot().set(0f, 0f);
        ctx.text(text, x, y, width, LINE_HEIGHT, paint, transform);
    }

    /** The text, shortened to fit {@code maxWidth} and ending in {@code suffix} if it had to be. */
    static String trim(RenderContext ctx, String text, float maxWidth, String suffix) {
        if (width(ctx, text) <= maxWidth) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width(ctx, text.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + suffix;
    }
}
