package stellartome;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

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

    @Config.Comment("Revert a tome that is turned into a book when it's dropped on the ground.")
    public static boolean revertOnDrop = true;

    private TomeConfig() {
    }

    @Mod.EventBusSubscriber(modid = StellarTome.MOD_ID)
    public static final class Listener {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (StellarTome.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(StellarTome.MOD_ID, Config.Type.INSTANCE);
            }
        }
    }
}
