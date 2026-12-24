package stellartome;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ItemTome extends Item {
    public ItemTome() {
        setRegistryName(StellarTome.MOD_ID, "tome");
        setTranslationKey(StellarTome.MOD_ID + ".tome");
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.MISC);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote) {
            StellarTome.openScreen.accept(hand == EnumHand.OFF_HAND);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        // A tome from a script written for Akashic Tome: move its books into this tome's own format.
        if (!world.isRemote) {
            TomeData.normalize(stack);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        List<ItemStack> books = TomeData.getBooks(stack);
        if (books.isEmpty()) {
            tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("stellartome.tooltip.empty"));
            return;
        }
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocalFormatted("stellartome.tooltip.count", books.size()));
        if (GuiScreen.isShiftKeyDown()) {
            for (ItemStack book : books) {
                tooltip.add(TextFormatting.DARK_PURPLE + " - " + TextFormatting.RESET + book.getDisplayName());
            }
        } else {
            tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocal("stellartome.tooltip.shift"));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return false;
    }
}
