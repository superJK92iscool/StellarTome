package stellartome.network;

import stellartome.StellarTome;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class TomeNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(StellarTome.MOD_ID);

    private TomeNetwork() {
    }

    public static void init() {
        CHANNEL.registerMessage(MessageTomeAction.Handler.class, MessageTomeAction.class, 0, Side.SERVER);
    }
}
