package stellartome;

import stellartome.network.TomeNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Stellar Tome: one book that holds all your guide books and turns into whichever one you pick.
 */
@Mod(modid = StellarTome.MOD_ID, name = "Stellar Tome", version = Tags.VERSION,
        dependencies = "required-after:unigui;after:akashictome", acceptedMinecraftVersions = "[1.12.2]")
public final class StellarTome {
    public static final String MOD_ID = "stellartome";
    public static final Logger LOG = LogManager.getLogger("Stellar Tome");

    @SidedProxy(clientSide = "stellartome.client.ClientProxy", serverSide = "stellartome.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        TomeNetwork.init();
        proxy.preInit();
    }
}
