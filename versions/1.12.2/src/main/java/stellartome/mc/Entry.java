package stellartome.mc;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import stellartome.BlockLookup;
import stellartome.ModItems;
import stellartome.TomeConfig;
import stellartome.TomeEvents;
import stellartome.client.LegacyClient;
import stellartome.network.TomeNetwork;

/** Minecraft 1.12.2 (Cleanroom). Called by {@code stellartome.boot.ForgeBoot}. */
public final class Entry {
    private Entry() {
    }

    public static void preInit(Object[] args) {
        TomeConfig.apply();
        TomeNetwork.init();
        // Classes, not objects: their handlers are static.
        MinecraftForge.EVENT_BUS.register(ModItems.class);
        MinecraftForge.EVENT_BUS.register(TomeConfig.Listener.class);
        MinecraftForge.EVENT_BUS.register(TomeEvents.class);
        MinecraftForge.EVENT_BUS.register(BlockLookup.class);
        if (FMLCommonHandler.instance().getSide().isClient()) {
            LegacyClient.preInit();
        }
    }

    public static void postInit(Object[] args) {
        if (FMLCommonHandler.instance().getSide().isClient()) {
            LegacyClient.postInit();
        }
    }
}
