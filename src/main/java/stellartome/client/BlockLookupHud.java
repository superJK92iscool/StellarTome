package stellartome.client;

import java.util.Map;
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
        String mod = BlockLookup.modOf(state);
        if (mod == null) {
            return;
        }
        String key = BlockLookup.bookKeyFor(held, mod);
        if (key == null) {
            return;
        }
        Map<String, ItemStack> books = TomeData.getBookMap(held);
        ItemStack book = books.get(key);
        if (book == null || book.isEmpty()) {
            return;
        }

        ScaledResolution res = event.getResolution();
        float x = res.getScaledWidth() / 2f + 8;
        float y = res.getScaledHeight() / 2f + 4;
        Gfx.item(book, x, y);
        FontRenderer font = mc.fontRenderer;
        String hint = I18n.format("stellartome.hud.hint");
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 18, y + 4, 0);
        GlStateManager.scale(0.75f, 0.75f, 1f);
        Gfx.text(hint, 0, 0, 0xFFE6DCFF, true);
        GlStateManager.popMatrix();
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
