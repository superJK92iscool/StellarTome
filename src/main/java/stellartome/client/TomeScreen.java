package stellartome.client;

import stellartome.StellarTome;
import stellartome.TomeData;
import stellartome.network.MessageTomeAction;
import stellartome.network.TomeNetwork;
import dev.sixik.unigui.api.math.MutableRect;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.screen.UniScreen;
import dev.sixik.unigui.widgets.containers.PanelWidget;
import dev.sixik.unigui.widgets.interaction.SearchField;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The tome's book picker, built with UniGUI: a starfield backdrop, a title bar with a search field, and a grid of the
 * books in the tome.
 */
public final class TomeScreen {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(StellarTome.MOD_ID, "textures/gui/background.png");
    /** Size of background.png, used to crop it to the screen without stretching. */
    private static final float BG_WIDTH = 1536f;
    private static final float BG_HEIGHT = 1024f;

    private static final int PANEL = 0x7008051A;
    private static final int PANEL_BORDER = 0xA0B49CFF;
    private static final int PANEL_GLOW = 0x30B49CFF;
    private static final int TITLE = 0xFFF4EEFF;
    private static final int MUTED = 0xFFB3A6D6;
    private static final int HEADER_HEIGHT = 26;
    private static final int FOOTER_HEIGHT = 16;

    @Nullable
    private static TomeScreen current;
    private static boolean tickHandlerRegistered;

    private final EnumHand hand;
    private final RootPanel root;
    private final BookGridWidget grid;
    private final SearchField search;
    private UniScreen screen;
    private String query = "";
    @Nullable
    private NBTTagCompound shownTag;
    private boolean shownOnce;
    private int bookCount;

    private TomeScreen(EnumHand hand) {
        this.hand = hand;
        grid = new BookGridWidget(this::onBookClicked);
        search = new SearchField();
        search.placeholder(I18n.format("stellartome.gui.search"));
        search.onSearchChanged(e -> {
            query = e.newQuery() == null ? "" : e.newQuery().trim().toLowerCase(Locale.ROOT);
            refresh(true);
        });
        root = new RootPanel();
        root.addChild(grid);
        root.addChild(search);
    }

    static void open(EnumHand hand) {
        if (!tickHandlerRegistered) {
            MinecraftForge.EVENT_BUS.register(TomeScreen.class);
            tickHandlerRegistered = true;
        }
        TomeScreen tomeScreen = new TomeScreen(hand);
        tomeScreen.refresh(true);
        tomeScreen.screen = new UniScreen(I18n.format("stellartome.gui.title"), tomeScreen.root)
                .scaleWithGameGui(true)
                .pauseGame(false)
                .onClose(() -> {
                    if (current == tomeScreen) {
                        current = null;
                    }
                });
        current = tomeScreen;
        tomeScreen.screen.openGui();
    }

    private ItemStack heldTome() {
        var player = Minecraft.getMinecraft().player;
        return player == null ? ItemStack.EMPTY : player.getHeldItem(hand);
    }

    /** Rebuilds the grid when the held tome changed (or {@code force}). */
    private void refresh(boolean force) {
        ItemStack tome = heldTome();
        NBTTagCompound tag = tome.getTagCompound();
        if (!force && shownOnce && (tag == null ? shownTag == null : tag.equals(shownTag))) {
            return;
        }
        shownOnce = true;
        shownTag = tag == null ? null : tag.copy();

        Map<String, ItemStack> books = TomeData.getBookMap(tome);
        bookCount = books.size();
        List<BookGridWidget.Entry> entries = new ArrayList<>();
        for (Map.Entry<String, ItemStack> book : books.entrySet()) {
            if (query.isEmpty() || matches(book.getValue(), query)) {
                entries.add(new BookGridWidget.Entry(book.getValue(), book.getKey()));
            }
        }
        entries.sort(Comparator.comparing((BookGridWidget.Entry e) -> e.stack().getDisplayName(),
                String.CASE_INSENSITIVE_ORDER).thenComparing(BookGridWidget.Entry::key));
        if (books.isEmpty()) {
            grid.setEntries(entries, I18n.format("stellartome.gui.empty"), I18n.format("stellartome.gui.empty2"));
        } else {
            grid.setEntries(entries, I18n.format("stellartome.gui.no_results"), "");
        }
    }

    private static boolean matches(ItemStack book, String query) {
        if (book.getDisplayName().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        return modName(book).toLowerCase(Locale.ROOT).contains(query);
    }

    private static String modName(ItemStack stack) {
        ResourceLocation id = stack.getItem().getRegistryName();
        if (id == null) {
            return "";
        }
        ModContainer mod = Loader.instance().getIndexedModList().get(id.getNamespace());
        return mod != null ? mod.getName() : id.getNamespace();
    }

    private void onBookClicked(BookGridWidget.Entry entry, boolean shift) {
        if (shift) {
            TomeNetwork.CHANNEL.sendToServer(
                    new MessageTomeAction(MessageTomeAction.Action.EXTRACT, hand, entry.key()));
        } else {
            TomeNetwork.CHANNEL.sendToServer(
                    new MessageTomeAction(MessageTomeAction.Action.MORPH, hand, entry.key()));
            screen.closeGui();
        }
    }

    /** Keeps the screen in sync with the held tome and closes it when the tome is gone. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        TomeScreen s = current;
        if (event.phase != TickEvent.Phase.END || s == null || s.screen == null) {
            return;
        }
        ItemStack held = s.heldTome();
        if (!TomeData.isTome(held) || TomeData.isMorphed(held)) {
            s.screen.closeGui();
            return;
        }
        s.refresh(false);
    }

    /** Root of the widget tree: places the widgets and draws the backdrop, panel, title and tooltip. */
    private final class RootPanel extends PanelWidget {
        private final MutableRect panel = new MutableRect();

        RootPanel() {
            renderCachingEnabled(false);
        }

        @Override
        public void arrange(RectView bounds) {
            super.arrange(bounds);
            float w = Math.min(380, bounds.width() - 24);
            float h = Math.min(270, bounds.height() - 24);
            float x = bounds.x() + (bounds.width() - w) / 2f;
            float y = bounds.y() + (bounds.height() - h) / 2f;
            panel.set(x, y, w, h);

            float searchW = Math.min(120, w * 0.4f);
            search.arrange(new MutableRect(x + w - searchW - 8, y + 6, searchW, 14));
            grid.arrange(new MutableRect(x + 8, y + HEADER_HEIGHT + 2, w - 13,
                    Math.max(10, h - HEADER_HEIGHT - FOOTER_HEIGHT - 4)));
        }

        @Override
        public void render(RenderContext context) {
            context.custom(backend -> drawBackdrop());
            super.render(context);
            context.custom(backend -> drawTooltip());
        }

        private void drawBackdrop() {
            RectView b = layoutBounds();
            // Cover the screen with the starfield, cropping instead of stretching.
            float screenAspect = b.width() / b.height();
            float imageAspect = BG_WIDTH / BG_HEIGHT;
            float u0 = 0, v0 = 0, u1 = 1, v1 = 1;
            if (screenAspect > imageAspect) {
                float visible = imageAspect / screenAspect;
                v0 = (1 - visible) / 2f;
                v1 = v0 + visible;
            } else {
                float visible = screenAspect / imageAspect;
                u0 = (1 - visible) / 2f;
                u1 = u0 + visible;
            }
            Gfx.texture(BACKGROUND, b.x(), b.y(), b.width(), b.height(), u0, v0, u1, v1);
            Gfx.fillGradient(b.x(), b.y(), b.width(), b.height(), 0x30000000, 0x60000000);

            // Panel
            float x = panel.x(), y = panel.y(), w = panel.width(), h = panel.height();
            Gfx.border(x - 2, y - 2, w + 4, h + 4, PANEL_GLOW);
            Gfx.fillRect(x, y, w, h, PANEL);
            Gfx.border(x, y, w, h, PANEL_BORDER);
            Gfx.fillRect(x + 6, y + HEADER_HEIGHT - 2, w - 12, 1, 0x60B49CFF);
            Gfx.fillRect(x + 6, y + h - FOOTER_HEIGHT, w - 12, 1, 0x40B49CFF);

            FontRenderer font = Minecraft.getMinecraft().fontRenderer;
            String title = "\u2726 " + I18n.format("stellartome.gui.title");
            Gfx.text(title, x + 9, y + 9, TITLE, true);
            String count = I18n.format("stellartome.gui.count", bookCount);
            float countX = x + 9 + font.getStringWidth(title) + 8;
            if (countX + font.getStringWidth(count) < search.layoutBounds().x() - 4) {
                Gfx.text(count, countX, y + 9, MUTED, true);
            }

            String hint = font.trimStringToWidth(I18n.format("stellartome.gui.hint"), (int) (w - 12));
            Gfx.text(hint, x + (w - font.getStringWidth(hint)) / 2f, y + h - FOOTER_HEIGHT + 4, MUTED, false);
        }

        private void drawTooltip() {
            BookGridWidget.Entry hovered = grid.hoveredEntry();
            if (hovered == null) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            ItemStack stack = hovered.stack();
            List<String> lines = new ArrayList<>(stack.getTooltip(mc.player,
                    mc.gameSettings.advancedItemTooltips ? ITooltipFlag.TooltipFlags.ADVANCED
                            : ITooltipFlag.TooltipFlags.NORMAL));
            if (lines.isEmpty()) {
                return;
            }
            lines.set(0, stack.getRarity().color + lines.get(0));
            for (int i = 1; i < lines.size(); i++) {
                lines.set(i, TextFormatting.GRAY + lines.get(i));
            }
            lines.add(TextFormatting.BLUE + "" + TextFormatting.ITALIC + modName(stack));

            RectView b = layoutBounds();
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(0, 0, 400);
                GuiUtils.drawHoveringText(stack, lines, (int) grid.mouseX(), (int) grid.mouseY(),
                        (int) b.width(), (int) b.height(), -1, mc.fontRenderer);
            } finally {
                GlStateManager.popMatrix();
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableDepth();
                GlStateManager.enableBlend();
                GlStateManager.color(1, 1, 1, 1);
            }
        }
    }
}
