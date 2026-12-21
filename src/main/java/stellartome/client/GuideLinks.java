package stellartome.client;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import stellartome.TomeConfig;

/**
 * The chat message offered when a block's mod has no book in the tome: the configured guide link for the mod (if
 * any), then a wiki search for the block (minecraft.wiki for vanilla blocks, ftbwiki.org for modded ones) and, for
 * modded blocks, the FTB Fandom wiki as a last resort. Links open only when the player clicks them (Minecraft asks
 * first).
 */
final class GuideLinks {
    private GuideLinks() {
    }

    static void show(IBlockState state, BlockPos pos, @Nullable String mod) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) {
            return;
        }
        String blockName = blockName(mc, state, pos);
        String modName = mod == null ? "Minecraft" : modName(mod);

        ITextComponent message = new TextComponentString("\u2726 ").setStyle(
                new Style().setColor(TextFormatting.LIGHT_PURPLE));
        if (mod == null) {
            message.appendSibling(gray(new TextComponentTranslation("stellartome.message.vanilla", blockName)));
        } else {
            message.appendSibling(gray(new TextComponentTranslation("stellartome.message.no_book", modName)));
        }

        ITextComponent links = new TextComponentString("  ");
        boolean any = false;
        if (mod != null) {
            String guide = configuredGuide(mod);
            if (guide != null) {
                String url = guide.replace("{block}", encode(blockName)).replace("{mod}", encode(modName));
                any |= append(links, link(I18n.format("stellartome.message.link.guide", modName), url), false);
            }
            any |= append(links, wikiLink(TomeConfig.modWikiUrl, blockName, true), any);
            ITextComponent fallback = wikiLink(TomeConfig.fallbackWikiUrl, blockName, false);
            if (fallback != null) {
                if (any) {
                    links.appendSibling(new TextComponentString("  "));
                    links.appendSibling(gray(new TextComponentTranslation("stellartome.message.not_there")));
                    links.appendSibling(new TextComponentString(" "));
                }
                links.appendSibling(fallback);
                any = true;
            }
        } else {
            any |= append(links, wikiLink(TomeConfig.vanillaWikiUrl, blockName, true), false);
        }

        mc.player.sendMessage(message);
        if (any) {
            mc.player.sendMessage(links);
        }
    }

    private static boolean append(ITextComponent to, @Nullable ITextComponent link, boolean separator) {
        if (link == null) {
            return false;
        }
        if (separator) {
            to.appendSibling(new TextComponentString("  "));
        }
        to.appendSibling(link);
        return true;
    }

    /** A clickable [label] that opens {@code url}, or null when there is no usable url. */
    @Nullable
    private static ITextComponent link(String label, @Nullable String url) {
        if (!isWebUrl(url)) {
            return null;
        }
        ITextComponent text = new TextComponentString("[" + label + "]");
        text.setStyle(new Style()
                .setColor(TextFormatting.AQUA)
                .setUnderlined(true)
                .setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(url))));
        return text;
    }

    /** A link to a wiki search for the block, labelled with the wiki's name (and the block's, if asked). */
    @Nullable
    private static ITextComponent wikiLink(@Nullable String template, String blockName, boolean withBlock) {
        String name = wikiName(template);
        if (name == null) {
            return null;
        }
        String label = withBlock ? I18n.format("stellartome.message.link.wiki", name, blockName) : name;
        return link(label, wikiUrl(template, blockName));
    }

    /**
     * What the first link offered for a block of {@code mod} (null for vanilla) is called: the mod's configured
     * guide, else the wiki. Null if no link would be offered. Shown next to the crosshair.
     */
    @Nullable
    static String primaryLinkName(@Nullable String mod) {
        if (mod == null) {
            return wikiName(TomeConfig.vanillaWikiUrl);
        }
        if (isWebUrl(configuredGuide(mod))) {
            return I18n.format("stellartome.message.link.guide", modName(mod));
        }
        String wiki = wikiName(TomeConfig.modWikiUrl);
        return wiki != null ? wiki : wikiName(TomeConfig.fallbackWikiUrl);
    }

    /** A wiki's display name, from the host of its address; null if the address is empty or not a web address. */
    @Nullable
    static String wikiName(@Nullable String template) {
        if (template == null || !isWebUrl(template.trim())) {
            return null;
        }
        String host;
        try {
            host = new URI(template.trim().replace("{query}", "x")).getHost();
        } catch (URISyntaxException e) {
            return null;
        }
        if (host == null) {
            return null;
        }
        host = host.toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) {
            host = host.substring(4);
        }
        switch (host) {
            case "minecraft.wiki":
                return I18n.format("stellartome.wiki.minecraft");
            case "ftbwiki.org":
                return I18n.format("stellartome.wiki.ftb");
            case "ftb.fandom.com":
                return I18n.format("stellartome.wiki.ftb_fandom");
            default:
                return host;
        }
    }

    private static boolean isWebUrl(@Nullable String url) {
        if (url == null) {
            return false;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    @Nullable
    private static String wikiUrl(@Nullable String template, String blockName) {
        if (template == null || template.trim().isEmpty()) {
            return null;
        }
        return template.trim().replace("{query}", encode(blockName));
    }

    @Nullable
    private static String configuredGuide(String mod) {
        for (String entry : TomeConfig.guideLinks) {
            int eq = entry.indexOf('=');
            if (eq > 0 && entry.substring(0, eq).trim().equalsIgnoreCase(mod)) {
                String url = entry.substring(eq + 1).trim();
                return url.isEmpty() ? null : url;
            }
        }
        return null;
    }

    private static String blockName(Minecraft mc, IBlockState state, BlockPos pos) {
        try {
            ItemStack pick = state.getBlock().getPickBlock(state, mc.objectMouseOver, mc.world, pos, mc.player);
            if (!pick.isEmpty()) {
                return TextFormatting.getTextWithoutFormattingCodes(pick.getDisplayName());
            }
        } catch (RuntimeException ignored) {
            // fall back to the block's own name
        }
        return state.getBlock().getLocalizedName();
    }

    private static String modName(String mod) {
        ModContainer container = Loader.instance().getIndexedModList().get(mod);
        return container != null ? container.getName() : mod;
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static ITextComponent gray(ITextComponent text) {
        text.getStyle().setColor(TextFormatting.GRAY);
        return text;
    }
}
