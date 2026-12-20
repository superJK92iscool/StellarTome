package stellartome.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Small immediate-mode drawing helpers, used inside UniGUI's {@code RenderContext.custom(...)} callbacks.
 */
final class Gfx {
    private Gfx() {
    }

    static void fillRect(float x, float y, float w, float h, int argb) {
        fillGradient(x, y, w, h, argb, argb);
    }

    static void fillGradient(float x, float y, float w, float h, int top, int bottom) {
        if (w <= 0 || h <= 0) {
            return;
        }
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(buffer, x + w, y, top);
        vertex(buffer, x, y, top);
        vertex(buffer, x, y + h, bottom);
        vertex(buffer, x + w, y + h, bottom);
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    static void border(float x, float y, float w, float h, int argb) {
        fillRect(x, y, w, 1, argb);
        fillRect(x, y + h - 1, w, 1, argb);
        fillRect(x, y + 1, 1, h - 2, argb);
        fillRect(x + w - 1, y + 1, 1, h - 2, argb);
    }

    private static void vertex(BufferBuilder buffer, float x, float y, int argb) {
        buffer.pos(x, y, 0).color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                .endVertex();
    }

    static void texture(ResourceLocation texture, float x, float y, float w, float h,
            float u0, float v0, float u1, float v1) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1f, 1f, 1f, 1f);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + h, 0).tex(u0, v1).endVertex();
        buffer.pos(x + w, y + h, 0).tex(u1, v1).endVertex();
        buffer.pos(x + w, y, 0).tex(u1, v0).endVertex();
        buffer.pos(x, y, 0).tex(u0, v0).endVertex();
        Tessellator.getInstance().draw();
    }

    static void text(String text, float x, float y, int color, boolean shadow) {
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().fontRenderer.drawString(text, x, y, color, shadow);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void item(ItemStack stack, float x, float y) {
        if (stack.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem renderItem = mc.getRenderItem();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, 0);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.enableTexture2D();
            GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            GlStateManager.enableRescaleNormal();
            RenderHelper.enableGUIStandardItemLighting();
            float oldZ = renderItem.zLevel;
            renderItem.zLevel = -100f;
            try {
                renderItem.renderItemAndEffectIntoGUI(mc.player, stack, 0, 0);
            } finally {
                renderItem.zLevel = oldZ;
            }
        } catch (RuntimeException e) {
            // A broken item model must not take the whole screen down.
        } finally {
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }
}
