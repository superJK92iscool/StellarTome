package stellartome.core;

/** The settings, shared by every version. Each version fills these from its config file. */
public final class TomeSettings {
    public static String[] whitelistedItems = {"minecraft:written_book", "minecraft:writable_book"};
    public static String[] blacklistedItems = {};
    public static String[] whitelistedNames = {
            "book", "tome", "lexicon", "nomicon", "manual", "knowledge", "pedia", "compendium", "guide",
            "codex", "journal", "grimoire", "binder", "notes", "almanac", "encyclopedia",
    };
    public static String[] blacklistedMods = {};
    public static boolean allowAnyItem = false;
    public static boolean forceAdd = true;
    public static boolean revertOnDrop = true;
    public static boolean blockLookup = true;
    public static boolean blockLookupHint = true;
    public static String[] modAliases = {};
    public static String[] guideLinks = {};
    public static String vanillaWikiUrl = "https://minecraft.wiki/w/Special:Search?search={query}";
    public static String modWikiUrl = "https://ftb.fandom.com/wiki/Special:Search?search={query}&go=Go";
    public static String fallbackWikiUrl = "https://ftbwiki.org/Special:Search?search={query}";
    public static String moddedWikiUrl = "https://moddedmc.wiki/en/browse?query={mod}";

    private TomeSettings() {
    }
}
