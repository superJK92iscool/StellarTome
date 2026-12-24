package stellartome.client;

import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.screen.UniHudRender;
import dev.sixik.unigui.api.screen.UniRenderLayer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;
import stellartome.BlockLookup;
import stellartome.ModItems;
import stellartome.StellarTome;
import stellartome.TomeData;
import stellartome.core.TomeAction;
import stellartome.core.WikiLinks;
import stellartome.core.client.ClientPlatform;
import stellartome.core.client.HintWidget;
import stellartome.core.client.TomeClient;
import stellartome.network.MessageTomeAction;
import stellartome.network.TomeNetwork;

/** The client side for Minecraft 1.12.2. */
public final class LegacyClient implements ClientPlatform {
    private LegacyClient() {
    }

    public static void preInit() {
        LegacyClient client = new LegacyClient();
        TomeClient.init(client);
        StellarTome.openScreen = TomeClient::openScreen;
        StellarTome.showLinks = (mod, block) -> {
            // The block under the crosshair is the one clicked, and its name is more exact here.
            Target target = client.target();
            TomeClient.showLinks(mod, target == null ? block : target.blockName());
        };
        MinecraftForge.EVENT_BUS.register(LegacyClient.class);
    }

    public static void postInit() {
        UniHudRender.register(new UniRenderLayer(new HintWidget()), ignored -> true, 40);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            TomeClient.tick();
        }
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(ModItems.TOME, 0,
                new ModelResourceLocation(ModItems.TOME.getRegistryName(), "inventory"));
    }

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    private static String plain(String text) {
        return TextFormatting.getTextWithoutFormattingCodes(text);
    }

    @Override
    public Object held(boolean offHand) {
        if (mc().player == null) {
            return null;
        }
        ItemStack stack = mc().player.getHeldItem(offHand ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
        return stack.isEmpty() ? null : stack;
    }

    @Override
    public boolean isTome(Object stack) {
        return TomeData.isTome((ItemStack) stack);
    }

    @Override
    public boolean isTurned(Object stack) {
        return TomeData.isMorphed((ItemStack) stack);
    }

    @Override
    public String turnedKey(Object stack) {
        return ((ItemStack) stack).getTagCompound().getString(TomeData.TAG_DEFINED_MOD);
    }

    @Override
    public Map<String, Object> books(Object stack) {
        return new TreeMap<>(TomeData.getBookMap((ItemStack) stack));
    }

    @Override
    public Map<String, Object> addable(Object tome) {
        return mc().player == null ? Map.of() : new TreeMap<>(TomeData.addable(mc().player, (ItemStack) tome));
    }

    @Override
    public Set<String> modsOf(String key, Object book) {
        return BlockLookup.modsOf(key, (ItemStack) book);
    }

    @Override
    public String name(Object stack) {
        return plain(((ItemStack) stack).getDisplayName());
    }

    @Override
    public String modNameOf(Object stack) {
        String mod = null;
        try {
            mod = ((ItemStack) stack).getItem().getCreatorModId((ItemStack) stack);
        } catch (RuntimeException ignored) {
            // some items can't tell
        }
        return mod == null ? "" : modName(mod);
    }

    @Override
    public String modName(String modId) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        return mod == null ? modId : mod.getName();
    }

    @Override
    public Object copy(Object stack) {
        return ((ItemStack) stack).copy();
    }

    @Override
    public boolean same(Object a, Object b) {
        return ItemStack.areItemStacksEqual((ItemStack) a, (ItemStack) b);
    }

    @Override
    public void drawItem(RenderContext context, Object stack, float x, float y) {
        context.custom(backend -> drawItem((ItemStack) stack, x, y));
    }

    private static void drawItem(ItemStack stack, float x, float y) {
        RenderItem renderItem = mc().getRenderItem();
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
                renderItem.renderItemAndEffectIntoGUI(mc().player, stack, 0, 0);
            } finally {
                renderItem.zLevel = oldZ;
            }
        } catch (RuntimeException e) {
            // A broken item model must not take the whole screen down.
        } finally {
            GlStateManager.popMatrix();
            restore();
        }
    }

    private static void restore() {
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    public void drawTooltip(RenderContext context, Object stack, float mouseX, float mouseY, float width,
            float height) {
        context.custom(backend -> drawTooltip((ItemStack) stack, mouseX, mouseY, width, height));
    }

    private void drawTooltip(ItemStack stack, float mouseX, float mouseY, float width, float height) {
        List<String> lines = new ArrayList<>(stack.getTooltip(mc().player, mc().gameSettings.advancedItemTooltips
                ? ITooltipFlag.TooltipFlags.ADVANCED : ITooltipFlag.TooltipFlags.NORMAL));
        if (lines.isEmpty()) {
            return;
        }
        lines.set(0, stack.getRarity().color + lines.get(0));
        for (int i = 1; i < lines.size(); i++) {
            lines.set(i, TextFormatting.GRAY + lines.get(i));
        }
        lines.add(TextFormatting.BLUE + "" + TextFormatting.ITALIC + modNameOf(stack));
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0, 0, 400);
            GuiUtils.drawHoveringText(stack, lines, (int) mouseX, (int) mouseY, (int) width, (int) height, -1,
                    mc().fontRenderer);
        } finally {
            GlStateManager.popMatrix();
            restore();
        }
    }

    @Override
    public boolean shiftDown() {
        return GuiScreen.isShiftKeyDown();
    }

    @Override
    public void clickSound() {
        mc().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public void send(TomeAction action, boolean offHand, String key) {
        TomeNetwork.CHANNEL.sendToServer(new MessageTomeAction(action, offHand, key));
    }

    @Override
    public void chat(List<List<WikiLinks.Part>> lines) {
        for (List<WikiLinks.Part> line : lines) {
            ITextComponent message = new TextComponentString("");
            for (WikiLinks.Part part : line) {
                if (!message.getSiblings().isEmpty()) {
                    message.appendText("  ");
                }
                message.appendSibling(component(part));
            }
            mc().player.sendMessage(message);
        }
    }

    private static ITextComponent component(WikiLinks.Part part) {
        if (part.url() == null) {
            return new TextComponentString(part.text()).setStyle(new Style().setColor(TextFormatting.GRAY));
        }
        return new TextComponentString("[" + part.text() + "]").setStyle(new Style()
                .setColor(TextFormatting.AQUA)
                .setUnderlined(true)
                .setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, part.url()))
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(part.url()))));
    }

    @Override
    public Target target() {
        RayTraceResult hit = mc().objectMouseOver;
        if (mc().world == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || hit.getBlockPos() == null) {
            return null;
        }
        IBlockState state = mc().world.getBlockState(hit.getBlockPos());
        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return null;
        }
        String name = null;
        try {
            // One block id can be many different blocks here; the item it drops as knows which one.
            ItemStack pick = state.getBlock().getPickBlock(state, hit, mc().world, hit.getBlockPos(), mc().player);
            if (!pick.isEmpty()) {
                name = plain(pick.getDisplayName());
            }
        } catch (RuntimeException ignored) {
            // fall back to the block's own name
        }
        return new Target(id.getNamespace(), name == null ? state.getBlock().getLocalizedName() : name);
    }

    @Override
    public boolean showHud() {
        return mc().player != null && mc().world != null && mc().currentScreen == null && !mc().gameSettings.hideGUI;
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.format(key, args);
    }
}
