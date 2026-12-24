package stellartome.boot;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** The mod class for NeoForge. */
@Mod("stellartome")
public final class NeoForgeBoot {
    public NeoForgeBoot(IEventBus modBus) {
        Targets.call(Targets.minecraftFromModList("net.neoforged.fml.ModList"), "neoforge", "Entry", "init", modBus);
    }
}
