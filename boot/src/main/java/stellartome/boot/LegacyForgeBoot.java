package stellartome.boot;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** The mod class for Forge 1.7.10 (GTNH). */
@Mod(modid = "stellartome", name = "Stellar Tome", version = BuildInfo.VERSION,
        dependencies = "required-after:unigui;required-after:lwjgl3ify;after:akashictome",
        acceptedMinecraftVersions = "[1.7.10]")
public final class LegacyForgeBoot {
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Targets.call("1.7.10", "gtnh", "Entry", "preInit");
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Targets.call("1.7.10", "gtnh", "Entry", "postInit");
    }
}
