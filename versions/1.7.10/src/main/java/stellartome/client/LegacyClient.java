package stellartome.client;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameData;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.screen.UniHudRender;
import dev.sixik.unigui.api.screen.UniRenderLayer;
import dev.sixik.unigui.gtnh.backend.GtnhGuiRenderBackend;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import stellartome.StellarTome;
import stellartome.TomeData;
import stellartome.core.BookRules;
import stellartome.core.TomeAction;
import stellartome.core.TomeSettings;
import stellartome.core.WikiLinks;
import stellartome.core.client.ClientPlatform;
import stellartome.core.client.HintWidget;
import stellartome.core.client.TomeClient;
import stellartome.network.ActionMessage;

/** The client side for Minecraft 1.7.10. There is no off hand here. */
public final class LegacyClient implements ClientPlatform {
    /** Set while a click on a block has been used, to also stop the click on air the game sends right after it. */
    private boolean blockClickUsed;

    private LegacyClient() {
    }

    public static void preInit() {
        LegacyClient client = new LegacyClient();
        TomeClient.init(client);
        StellarTome.openScreen = TomeClient::openScreen;
        StellarTome.showLinks = TomeClient::showLinks;
        MinecraftForge.EVENT_BUS.register(client);
        FMLCommonHandler.instance().bus().register(client);
    }

    public static void postInit() {
        UniHudRender.register(new UniRenderLayer(new HintWidget()), ignored -> true, 40);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            blockClickUsed = false;
            TomeClient.tick();
        }
    }

    /** Sneak + left-click on air turns a book back into the tome. */
    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        ItemStack held = (ItemStack) held(false);
        MovingObjectPosition hit = mc().objectMouseOver;
        if (event.button == 0 && event.buttonstate && held != null && mc().thePlayer.isSneaking()
                && (hit == null || hit.typeOfHit == MovingObjectPosition.MovingObjectType.MISS)
                && TomeData.isTurned(held)) {
            send(TomeAction.REVERT, false, "");
        }
    }

    /**
     * Sneak + right-click on a block. When the client cancels this click the server never hears of it, so the client
     * decides and asks the server to switch books.
     */
    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (!event.world.isRemote || event.entityPlayer != mc().thePlayer) {
            return;
        }
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR && blockClickUsed) {
            blockClickUsed = false;
            event.setCanceled(true);
            return;
        }
        ItemStack held = (ItemStack) held(false);
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !TomeSettings.blockLookup
                || !event.entityPlayer.isSneaking() || !(isTome(held) || isTurned(held))) {
            return;
        }
        Target target = target();
        if (target == null) {
            return;
        }
        // Vanilla blocks never switch books (a written book would match them all); they get a wiki link.
        String mod = BookRules.canonical(target.mod());
        boolean alreadyOpen = isTurned(held) && modsOf(turnedKey(held), held).contains(mod);
        String key = "minecraft".equals(target.mod()) || alreadyOpen ? null
                : BookRules.findBook(TomeData.books(held), mod, this::modsOf);
        if (key != null) {
            send(TomeAction.MORPH, false, key);
            mc().ingameGUI.func_110326_a(translate("stellartome.message.switched",
                    name(TomeData.books(held).get(key))), false);
        } else if (isTome(held)) {
            TomeClient.showLinks(target.mod(), target.blockName());
        } else {
            // A turned tome is left alone so the book can use the click.
            return;
        }
        blockClickUsed = true;
        event.setCanceled(true);
    }

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    private static String plain(String text) {
        return EnumChatFormatting.getTextWithoutFormattingCodes(text);
    }

    @Override
    public Object held(boolean offHand) {
        return offHand || mc().thePlayer == null ? null : mc().thePlayer.getHeldItem();
    }

    @Override
    public boolean isTome(Object stack) {
        return TomeData.isTome((ItemStack) stack);
    }

    @Override
    public boolean isTurned(Object stack) {
        return TomeData.isTurned((ItemStack) stack);
    }

    @Override
    public String turnedKey(Object stack) {
        return TomeData.turnedKey((ItemStack) stack);
    }

    @Override
    public Map<String, Object> books(Object stack) {
        return new TreeMap<>(TomeData.books((ItemStack) stack));
    }

    @Override
    public Map<String, Object> addable(Object tome) {
        return mc().thePlayer == null ? Map.of() : new TreeMap<>(TomeData.addable(mc().thePlayer, (ItemStack) tome));
    }

    @Override
    public Set<String> modsOf(String key, Object book) {
        return BookRules.modsOf(key, null, TomeData.itemId((ItemStack) book));
    }

    @Override
    public String name(Object stack) {
        return plain(((ItemStack) stack).getDisplayName());
    }

    @Override
    public String modNameOf(Object stack) {
        return modName(BookRules.namespace(TomeData.itemId((ItemStack) stack)));
    }

    @Override
    public String modName(String modId) {
        if ("minecraft".equals(modId)) {
            return "Minecraft";
        }
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            // Mod ids can have capital letters on this version.
            if (mod.getModId().equalsIgnoreCase(modId)) {
                return mod.getName();
            }
        }
        return modId;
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
        context.custom(backend -> {
            if (backend instanceof GtnhGuiRenderBackend minecraft) {
                minecraft.renderItemPreview((ItemStack) stack, x, y, 16f, 1f, false);
            }
        });
    }

    @Override
    public void drawTooltip(RenderContext context, Object stack, float mouseX, float mouseY, float width,
            float height) {
        context.custom(backend -> {
            if (backend instanceof GtnhGuiRenderBackend minecraft) {
                minecraft.renderVanillaTooltip((ItemStack) stack, mouseX, mouseY);
            }
        });
    }

    @Override
    public boolean shiftDown() {
        return GuiScreen.isShiftKeyDown();
    }

    @Override
    public void clickSound() {
        mc().getSoundHandler().playSound(
                PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1f));
    }

    @Override
    public void send(TomeAction action, boolean offHand, String key) {
        ActionMessage.CHANNEL.sendToServer(new ActionMessage(action, key));
    }

    @Override
    public void chat(List<List<WikiLinks.Part>> lines) {
        for (List<WikiLinks.Part> line : lines) {
            IChatComponent message = new ChatComponentText("");
            for (WikiLinks.Part part : line) {
                if (!message.getSiblings().isEmpty()) {
                    message.appendText("  ");
                }
                message.appendSibling(component(part));
            }
            mc().thePlayer.addChatMessage(message);
        }
    }

    private static IChatComponent component(WikiLinks.Part part) {
        if (part.url() == null) {
            return new ChatComponentText(part.text())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GRAY));
        }
        return new ChatComponentText("[" + part.text() + "]").setChatStyle(new ChatStyle()
                .setColor(EnumChatFormatting.AQUA)
                .setUnderlined(true)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, part.url()))
                .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(part.url()))));
    }

    @Override
    public Target target() {
        MovingObjectPosition hit = mc().objectMouseOver;
        if (mc().theWorld == null || hit == null
                || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return null;
        }
        Block block = mc().theWorld.getBlock(hit.blockX, hit.blockY, hit.blockZ);
        String id = GameData.getBlockRegistry().getNameForObject(block);
        if (id == null) {
            return null;
        }
        String name = null;
        try {
            // One block id can be many different blocks here; the item it drops as knows which one.
            ItemStack pick = block.getPickBlock(hit, mc().theWorld, hit.blockX, hit.blockY, hit.blockZ,
                    mc().thePlayer);
            if (pick != null && pick.getItem() != null) {
                name = plain(pick.getDisplayName());
            }
        } catch (RuntimeException ignored) {
            // fall back to the block's own name
        }
        return new Target(BookRules.namespace(id), name == null ? block.getLocalizedName() : name);
    }

    @Override
    public boolean showHud() {
        return mc().thePlayer != null && mc().theWorld != null && mc().currentScreen == null
                && !mc().gameSettings.hideGUI;
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.format(key, args);
    }
}
