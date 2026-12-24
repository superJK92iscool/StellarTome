package stellartome.boot;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * The mod class for Forge 1.20.1 and newer, and for 1.12.2. Their {@code @Mod} annotations share a name but not their
 * members: modern Forge reads {@code value}, 1.12.2 the others, and each ignores what it doesn't know.
 */
@Mod(value = "stellartome", modid = "stellartome", name = "Stellar Tome", version = BuildInfo.VERSION,
        dependencies = "required-after:unigui;after:akashictome", acceptedMinecraftVersions = "[1.12.2]")
public final class ForgeBoot {
    public ForgeBoot() {
        if (!isLegacy()) {
            Targets.call(Targets.minecraftFromModList("net.minecraftforge.fml.ModList"), "forge", "Entry", "init");
        }
    }

    private static boolean isLegacy() {
        try {
            Class.forName("net.minecraftforge.fml.common.Loader", false, ForgeBoot.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** 1.12.2 only. */
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Targets.call("1.12.2", "cleanroom", "Entry", "preInit");
    }

    /** 1.12.2 only. */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Targets.call("1.12.2", "cleanroom", "Entry", "postInit");
    }
}
