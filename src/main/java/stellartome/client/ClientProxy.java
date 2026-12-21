package stellartome.client;

import stellartome.StellarTome;
import stellartome.CommonProxy;
import stellartome.ModItems;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = StellarTome.MOD_ID, value = Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override
    public void openTomeScreen(EnumHand hand) {
        TomeScreen.open(hand);
    }

    @Override
    public void showGuideLinks(IBlockState state, BlockPos pos, @Nullable String mod) {
        GuideLinks.show(state, pos, mod);
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(ModItems.TOME, 0,
                new ModelResourceLocation(ModItems.TOME.getRegistryName(), "inventory"));
    }
}
