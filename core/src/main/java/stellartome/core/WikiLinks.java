package stellartome.core;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The links offered for a block whose mod has no book in the tome: the configured guide for the mod (if any), then a
 * wiki search for the block, then (modded blocks only) other wikis to try.
 */
public final class WikiLinks {
    /** Looks up a translation. */
    public interface Translator {
        String translate(String key, Object... args);
    }

    /** A piece of a chat message; a link if {@code url} isn't null. */
    public record Part(String text, String url) {
    }

    private WikiLinks() {
    }

    /**
     * The chat lines for a block.
     *
     * @param mod     the block's mod id, or null for vanilla blocks
     * @param modName the mod's display name
     */
    public static List<List<Part>> message(String mod, String modName, String blockName, Translator t) {
        List<List<Part>> lines = new ArrayList<>();
        lines.add(List.of(new Part(mod == null ? t.translate("stellartome.message.vanilla", blockName)
                : t.translate("stellartome.message.no_book", modName), null)));
        List<Part> links = new ArrayList<>();
        if (mod == null) {
            addWiki(links, TomeSettings.vanillaWikiUrl, "minecraft", modName, blockName, true, t);
        } else {
            String guide = configuredGuide(mod);
            if (isWebUrl(guide)) {
                links.add(new Part(t.translate("stellartome.message.link.guide", modName),
                        fill(guide, mod, modName, blockName)));
            }
            addWiki(links, TomeSettings.modWikiUrl, mod, modName, blockName, true, t);
            List<Part> others = new ArrayList<>();
            addWiki(others, TomeSettings.fallbackWikiUrl, mod, modName, blockName, false, t);
            addWiki(others, TomeSettings.moddedWikiUrl, mod, modName, blockName, false, t);
            if (!links.isEmpty() && !others.isEmpty()) {
                links.add(new Part(t.translate("stellartome.message.not_there"), null));
            }
            links.addAll(others);
        }
        if (!links.isEmpty()) {
            lines.add(links);
        }
        return lines;
    }

    private static void addWiki(List<Part> links, String template, String mod, String modName, String blockName,
            boolean withBlock, Translator t) {
        String name = wikiName(template, t);
        if (name != null) {
            links.add(new Part(withBlock ? t.translate("stellartome.message.link.wiki", name, blockName) : name,
                    fill(template.trim(), mod, modName, blockName)));
        }
    }

    private static String fill(String url, String mod, String modName, String blockName) {
        return url.replace("{query}", encode(blockName)).replace("{block}", encode(blockName))
                .replace("{modid}", encode(mod)).replace("{mod}", encode(modName));
    }

    /** What the first link for a block of {@code mod} (null for vanilla) is called, or null if there would be none. */
    public static String firstLinkName(String mod, String modName, Translator t) {
        if (mod == null) {
            return wikiName(TomeSettings.vanillaWikiUrl, t);
        }
        if (isWebUrl(configuredGuide(mod))) {
            return t.translate("stellartome.message.link.guide", modName);
        }
        for (String url : new String[] {TomeSettings.modWikiUrl, TomeSettings.fallbackWikiUrl,
                TomeSettings.moddedWikiUrl}) {
            String name = wikiName(url, t);
            if (name != null) {
                return name;
            }
        }
        return null;
    }

    /** A wiki's display name, from the host of its address; null if it isn't a web address. */
    static String wikiName(String template, Translator t) {
        if (template == null || !isWebUrl(template.trim())) {
            return null;
        }
        String host;
        try {
            host = new URI(template.trim().replaceAll("\\{\\w+}", "x")).getHost();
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
        return switch (host) {
            case "minecraft.wiki" -> t.translate("stellartome.wiki.minecraft");
            case "ftbwiki.org" -> t.translate("stellartome.wiki.ftb");
            case "ftb.fandom.com" -> t.translate("stellartome.wiki.ftb_fandom");
            case "moddedmc.wiki" -> t.translate("stellartome.wiki.moddedmc");
            default -> host;
        };
    }

    private static String configuredGuide(String mod) {
        for (String entry : TomeSettings.guideLinks) {
            int eq = entry.indexOf('=');
            if (eq > 0 && entry.substring(0, eq).trim().equalsIgnoreCase(mod)) {
                return entry.substring(eq + 1).trim();
            }
        }
        return null;
    }

    private static boolean isWebUrl(String url) {
        if (url == null) {
            return false;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
