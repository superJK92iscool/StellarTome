package stellartome.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import stellartome.BlockLookup;
import stellartome.StellarTome;
import stellartome.TomeConfig;
import stellartome.TomeData;

/**
 * While holding the tome and looking at a block whose mod has a book in it, shows that book's icon next to the
 * crosshair with a "sneak + right-click" hint.
 */
@Mod.EventBusSubscriber(modid = StellarTome.MOD_ID, value = Side.CLIENT)
public final class BlockLookupHud {
    private BlockLookupHud() {
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS
                || !TomeConfig.blockLookup || !TomeConfig.blockLookupHint) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null || mc.currentScreen != null || mc.gameSettings.hideGUI) {
            return;
        }
        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || hit.getBlockPos() == null) {
            return;
        }
        ItemStack held = heldTome(mc);
        if (held.isEmpty()) {
            return;
        }
        IBlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (state.getBlock().getRegistryName() == null) {
            return;
        }
        ScaledResolution res = event.getResolution();
        float x = res.getScaledWidth() / 2f + 8;
        float y = res.getScaledHeight() / 2f + 4;

        String mod = BlockLookup.modOf(state); // null for vanilla blocks
        if (mod != null) {
            String key = BlockLookup.bookKeyFor(held, mod);
            if (key != null) {
                ItemStack book = TomeData.getBookMap(held).get(key);
                if (book != null && !book.isEmpty()) {
                    drawBookHint(mc, book, x, y);
                }
                return;
            }
        }
        // No book for it: a sneak + right-click with the tome offers links, so say where the first one goes.
        // (A tome turned into a book leaves the click to the book instead.)
        if (TomeData.isTome(held) && !TomeData.isMorphed(held)) {
            String wiki = GuideLinks.primaryLinkName(mod);
            if (wiki != null) {
                drawWikiHint(mc, wiki, x, y);
            }
        }
    }

    private static void drawBookHint(Minecraft mc, ItemStack book, float x, float y) {
        Gfx.item(book, x, y);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 18, y + 4, 0);
        GlStateManager.scale(0.75f, 0.75f, 1f);
        Gfx.text(I18n.format("stellartome.hud.hint"), 0, 0, 0xFFE6DCFF, true);
        GlStateManager.popMatrix();
        restore(mc);
    }

    /** A small label: a star in the tome's colours, then "Sneak + right-click: <wiki>" with the wiki highlighted. */
    private static void drawWikiHint(Minecraft mc, String wiki, float x, float y) {
        FontRenderer font = mc.fontRenderer;
        String prefix = I18n.format("stellartome.hud.wiki", "");
        String text = "\u2726 " + prefix;
        float scale = 0.75f;
        int width = font.getStringWidth(text) + font.getStringWidth(wiki);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + 4, 0);
        GlStateManager.scale(scale, scale, 1f);
        Gfx.fillRect(-3, -3, width + 6, font.FONT_HEIGHT + 5, 0x90100A24);
        Gfx.border(-3, -3, width + 6, font.FONT_HEIGHT + 5, 0x80B49CFF);
        Gfx.text("\u2726 ", 0, 0, 0xFFD9CCFF, true);
        float px = font.getStringWidth("\u2726 ");
        Gfx.text(prefix, px, 0, 0xFFE6DCFF, true);
        Gfx.text(wiki, px + font.getStringWidth(prefix), 0, 0xFF7FE0FF, true);
        GlStateManager.popMatrix();
        restore(mc);
    }

    private static void restore(Minecraft mc) {
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableAlpha();
        mc.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.ICONS);
    }

    /** The tome (or turned tome) in the main hand, else the off hand, else empty. */
    private static ItemStack heldTome(Minecraft mc) {
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = mc.player.getHeldItem(hand);
            if (TomeData.isTome(stack) || TomeData.isMorphed(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
