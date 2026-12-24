package stellartome.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes {@link TomeSettings} as {@code config/stellartome.cfg}. Used by every version except 1.12.2, which
 * has Forge's own config system (and in-game config screen).
 *
 * <pre>
 * # comment
 * name = value
 * list = [
 *     entry
 * ]
 * </pre>
 */
public final class SettingsFile {
    private SettingsFile() {
    }

    /** Loads the file if there is one, then writes it back so that new settings show up in it. */
    public static void loadAndSave(Path file) throws IOException {
        if (Files.exists(file)) {
            apply(parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
        }
        String text = write();
        if (!Files.exists(file) || !text.equals(Files.readString(file, StandardCharsets.UTF_8))) {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, text, StandardCharsets.UTF_8);
        }
    }

    /** Name to values; a plain value is a list of one. */
    static Map<String, List<String>> parse(List<String> lines) {
        Map<String, List<String>> values = new LinkedHashMap<>();
        List<String> list = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (list != null) {
                if (line.equals("]")) {
                    list = null;
                } else {
                    list.add(line);
                }
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String name = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            List<String> entries = new ArrayList<>();
            values.put(name, entries);
            if (value.equals("[")) {
                list = entries;
            } else if (!value.equals("[]")) {
                entries.add(value);
            }
        }
        return values;
    }

    static void apply(Map<String, List<String>> v) {
        TomeSettings.whitelistedItems = list(v, "whitelistedItems", TomeSettings.whitelistedItems);
        TomeSettings.blacklistedItems = list(v, "blacklistedItems", TomeSettings.blacklistedItems);
        TomeSettings.whitelistedNames = list(v, "whitelistedNames", TomeSettings.whitelistedNames);
        TomeSettings.blacklistedMods = list(v, "blacklistedMods", TomeSettings.blacklistedMods);
        TomeSettings.allowAnyItem = bool(v, "allowAnyItem", TomeSettings.allowAnyItem);
        TomeSettings.forceAdd = bool(v, "forceAdd", TomeSettings.forceAdd);
        TomeSettings.revertOnDrop = bool(v, "revertOnDrop", TomeSettings.revertOnDrop);
        TomeSettings.blockLookup = bool(v, "blockLookup", TomeSettings.blockLookup);
        TomeSettings.blockLookupHint = bool(v, "blockLookupHint", TomeSettings.blockLookupHint);
        TomeSettings.modAliases = list(v, "modAliases", TomeSettings.modAliases);
        TomeSettings.guideLinks = list(v, "guideLinks", TomeSettings.guideLinks);
        TomeSettings.vanillaWikiUrl = string(v, "vanillaWikiUrl", TomeSettings.vanillaWikiUrl);
        TomeSettings.modWikiUrl = string(v, "modWikiUrl", TomeSettings.modWikiUrl);
        TomeSettings.fallbackWikiUrl = string(v, "fallbackWikiUrl", TomeSettings.fallbackWikiUrl);
        TomeSettings.moddedWikiUrl = string(v, "moddedWikiUrl", TomeSettings.moddedWikiUrl);
    }

    private static String[] list(Map<String, List<String>> v, String name, String[] fallback) {
        List<String> entries = v.get(name);
        return entries == null ? fallback : entries.stream().filter(e -> !e.isEmpty()).toArray(String[]::new);
    }

    private static String string(Map<String, List<String>> v, String name, String fallback) {
        List<String> entries = v.get(name);
        return entries == null ? fallback : entries.isEmpty() ? "" : entries.get(0);
    }

    private static boolean bool(Map<String, List<String>> v, String name, boolean fallback) {
        String value = string(v, name, "");
        return value.equalsIgnoreCase("true") || (!value.equalsIgnoreCase("false") && fallback);
    }

    static String write() {
        StringBuilder out = new StringBuilder("# Stellar Tome settings. Changes apply after restarting the game.\n");
        list(out, "whitelistedItems", TomeSettings.whitelistedItems,
                "Items that can always be put into the tome, as registry names (modid:item).");
        list(out, "blacklistedItems", TomeSettings.blacklistedItems,
                "Items that can never be put into the tome. Checked before everything else.");
        list(out, "whitelistedNames", TomeSettings.whitelistedNames,
                "Modded items whose registry name contains one of these words can be put into the tome.");
        list(out, "blacklistedMods", TomeSettings.blacklistedMods,
                "Mods whose items can't be put into the tome by name matching, by mod id.");
        value(out, "allowAnyItem", TomeSettings.allowAnyItem, "Let any item at all be put into the tome.");
        value(out, "forceAdd", TomeSettings.forceAdd,
                "Let the add button in the tome's screen put in modded items that aren't recognised as books, except blocks,",
                "food and things with durability. On a server, the server's setting counts.");
        value(out, "revertOnDrop", TomeSettings.revertOnDrop,
                "Turn a tome that is turned into a book back into the tome when it's dropped.");
        value(out, "blockLookup", TomeSettings.blockLookup,
                "Sneak + right-click a block to switch to the book for its mod, or get guide links in chat.");
        value(out, "blockLookupHint", TomeSettings.blockLookupHint,
                "Show next to the crosshair what a sneak + right-click would do.");
        list(out, "modAliases", TomeSettings.modAliases,
                "Use another mod's book for a mod's blocks, as blockmod=bookmod.");
        list(out, "guideLinks", TomeSettings.guideLinks,
                "Guide links for mods without a book in the tome, as modid=url. Shown before the wiki links.",
                "{block} is replaced by the block's name and {mod} by the mod's name.");
        value(out, "vanillaWikiUrl", TomeSettings.vanillaWikiUrl,
                "Wiki for vanilla blocks. {query} is replaced by the block's name. Empty for no link.");
        value(out, "modWikiUrl", TomeSettings.modWikiUrl, "Wiki for modded blocks without a book in the tome.");
        value(out, "fallbackWikiUrl", TomeSettings.fallbackWikiUrl,
                "Second wiki for modded blocks, offered in case the page isn't on the first one.");
        value(out, "moddedWikiUrl", TomeSettings.moddedWikiUrl,
                "Third wiki for modded blocks. moddedmc.wiki is sorted by mod and has no block search to link to, so",
                "this searches for the mod: {mod} is replaced by its name. {modid} (its id) works too.");
        return out.toString();
    }

    private static void value(StringBuilder out, String name, Object value, String... comment) {
        comment(out, comment);
        out.append(name).append(" = ").append(value).append('\n');
    }

    private static void list(StringBuilder out, String name, String[] entries, String... comment) {
        comment(out, comment);
        if (entries.length == 0) {
            out.append(name).append(" = []\n");
            return;
        }
        out.append(name).append(" = [\n");
        for (String entry : entries) {
            out.append("    ").append(entry).append('\n');
        }
        out.append("]\n");
    }

    private static void comment(StringBuilder out, String... lines) {
        out.append('\n');
        for (String line : lines) {
            out.append("# ").append(line).append('\n');
        }
    }
}
