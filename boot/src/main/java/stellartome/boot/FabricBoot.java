package stellartome.boot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** The entrypoints for Fabric. */
public final class FabricBoot implements ModInitializer, ClientModInitializer {
    @Override
    public void onInitialize() {
        Targets.call(minecraft(), "fabric", "Entry", "init");
    }

    @Override
    public void onInitializeClient() {
        Targets.call(minecraft(), "fabric", "ClientEntry", "init");
    }

    private static String minecraft() {
        return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion()
                .getFriendlyString();
    }
}
