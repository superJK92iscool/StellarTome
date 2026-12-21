package stellartome.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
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
                any |= append(links, link("stellartome.message.link.guide", url, modName), false);
            }
            any |= append(links, link("stellartome.message.link.ftb_wiki",
                    wikiUrl(TomeConfig.modWikiUrl, blockName), blockName), any);
            ITextComponent fallback = link("stellartome.message.link.fandom",
                    wikiUrl(TomeConfig.fallbackWikiUrl, blockName), blockName);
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
            any |= append(links, link("stellartome.message.link.minecraft_wiki",
                    wikiUrl(TomeConfig.vanillaWikiUrl, blockName), blockName), false);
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
    private static ITextComponent link(String labelKey, @Nullable String url, String arg) {
        if (url == null) {
            return null;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
            return null;
        }
        ITextComponent label = new TextComponentString("[")
                .appendSibling(new TextComponentTranslation(labelKey, arg))
                .appendText("]");
        label.setStyle(new Style()
                .setColor(TextFormatting.AQUA)
                .setUnderlined(true)
                .setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(url))));
        return label;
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
