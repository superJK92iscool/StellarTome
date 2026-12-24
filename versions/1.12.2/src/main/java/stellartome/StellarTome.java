package stellartome;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Stellar Tome: one book that holds all your guide books and turns into whichever one you pick.
 *
 * <p>The {@code @Mod} class is {@code stellartome.boot.ForgeBoot}. Don't use {@code @Mod}, {@code @SidedProxy} or
 * {@code @Mod.EventBusSubscriber} here: these classes sit in one jar with the ones for newer versions of Forge, which
 * would pick those annotations up too.
 */
public final class StellarTome {
    public static final String MOD_ID = "stellartome";
    public static final Logger LOG = LogManager.getLogger("Stellar Tome");

    /** Opens the book picker for the main or off hand. Only does something on the client. */
    public static Consumer<Boolean> openScreen = offHand -> { };
    /** Shows guide links for a block (mod id, block name). Only does something on the client. */
    public static BiConsumer<String, String> showLinks = (mod, block) -> { };

    private StellarTome() {
    }
}
