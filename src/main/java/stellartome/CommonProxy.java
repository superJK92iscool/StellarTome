package stellartome;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

public class CommonProxy {
    public void preInit() {
    }

    /** Opens the tome screen for the stack in the given hand. Only does something on the client. */
    public void openTomeScreen(EnumHand hand) {
    }

    /**
     * Shows guide links in chat for a block whose mod has no book in the tome. {@code mod} is null for vanilla
     * blocks. Only does something on the client.
     */
    public void showGuideLinks(IBlockState state, BlockPos pos, @Nullable String mod) {
    }
}
