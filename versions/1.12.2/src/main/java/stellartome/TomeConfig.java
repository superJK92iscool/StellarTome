package stellartome;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import stellartome.core.TomeSettings;

@Config(modid = StellarTome.MOD_ID)
public final class TomeConfig {
    @Config.Comment({"Items that can always be put into the tome, as registry names (modid:item).",
            "Add a ':meta' suffix to only allow one metadata value, for example thaumcraft:thaumonomicon:0.",
            "Some guide items are always allowed without being listed here, such as the Matter Overdrive Data Pad."})
    public static String[] whitelistedItems = {
            "minecraft:written_book",
            "minecraft:writable_book",
    };

    @Config.Comment({"Items that can never be put into the tome, as registry names (modid:item[:meta]).",
            "Checked before everything else."})
    public static String[] blacklistedItems = {};

    @Config.Comment({"Modded items whose registry path contains one of these words can be put into the tome.",
            "Items from vanilla Minecraft are not matched by name; use whitelistedItems for those."})
    public static String[] whitelistedNames = {
            "book", "tome", "lexicon", "nomicon", "manual", "knowledge", "pedia", "compendium", "guide",
            "codex", "journal", "grimoire", "binder", "notes", "almanac", "encyclopedia",
    };

    @Config.Comment("Mods whose items can never be put into the tome (by name matching), by mod id.")
    public static String[] blacklistedMods = {};

    @Config.Comment("Let any item at all be put into the tome.")
    public static boolean allowAnyItem = false;

    @Config.Comment({"Let the add button in the tome's screen put in modded items that aren't recognised as books, except blocks,",
            "food and things with durability. On a server, the server's setting counts."})
    public static boolean forceAdd = true;

    @Config.Comment("Revert a tome that is turned into a book when it's dropped on the ground.")
    public static boolean revertOnDrop = true;

    @Config.Comment({"Sneak + right-click a block with the tome to switch to the book for that block's mod.",
            "If the tome has no book for it, a chat message offers links to a guide instead."})
    public static boolean blockLookup = true;

    @Config.Comment("Show the book a sneak + right-click would switch to next to the crosshair.")
    public static boolean blockLookupHint = true;

    @Config.Comment({"Use another mod's book for a mod's blocks, as blockmod=bookmod.",
            "Example: myaddon=immersiveengineering makes myaddon's blocks open the Immersive Engineering manual."})
    public static String[] modAliases = {};

    @Config.Comment({"Guide links for mods without a book in the tome, as modid=url. Shown before the wiki links.",
            "In the url, {block} is replaced by the block's name and {mod} by the mod's name."})
    public static String[] guideLinks = {};

    @Config.Comment({"Wiki for vanilla blocks. {query} is replaced by the block's name. Empty for no link."})
    public static String vanillaWikiUrl = "https://minecraft.wiki/w/Special:Search?search={query}";

    @Config.Comment({"Wiki for modded blocks without a book in the tome. {query} is replaced by the block's name.",
            "Empty for no link."})
    public static String modWikiUrl = "https://ftb.fandom.com/wiki/Special:Search?search={query}&go=Go";

    @Config.Comment({"Second wiki for modded blocks, offered after modWikiUrl in case the page isn't there.",
            "{query} is replaced by the block's name. Empty for no link."})
    public static String fallbackWikiUrl = "https://ftbwiki.org/Special:Search?search={query}";

    @Config.Comment({"Third wiki for modded blocks. moddedmc.wiki is sorted by mod and has no block search to link to,",
            "so this searches for the mod: {mod} is replaced by its name. {modid} (its id) works too.",
            "Empty for no link."})
    public static String moddedWikiUrl = "https://moddedmc.wiki/en/browse?query={mod}";

    private TomeConfig() {
    }

    /** Copies the values to where the shared code reads them. */
    public static void apply() {
        TomeSettings.whitelistedItems = whitelistedItems;
        TomeSettings.blacklistedItems = blacklistedItems;
        TomeSettings.whitelistedNames = whitelistedNames;
        TomeSettings.blacklistedMods = blacklistedMods;
        TomeSettings.allowAnyItem = allowAnyItem;
        TomeSettings.forceAdd = forceAdd;
        TomeSettings.revertOnDrop = revertOnDrop;
        TomeSettings.blockLookup = blockLookup;
        TomeSettings.blockLookupHint = blockLookupHint;
        TomeSettings.modAliases = modAliases;
        TomeSettings.guideLinks = guideLinks;
        TomeSettings.vanillaWikiUrl = vanillaWikiUrl;
        TomeSettings.modWikiUrl = modWikiUrl;
        TomeSettings.fallbackWikiUrl = fallbackWikiUrl;
        TomeSettings.moddedWikiUrl = moddedWikiUrl;
    }

    public static final class Listener {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (StellarTome.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(StellarTome.MOD_ID, Config.Type.INSTANCE);
                apply();
            }
        }
    }
}
