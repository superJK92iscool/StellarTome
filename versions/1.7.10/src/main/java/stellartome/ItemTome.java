package stellartome;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

public final class ItemTome extends Item {
    public static ItemTome INSTANCE;

    public ItemTome() {
        setUnlocalizedName(StellarTome.MOD_ID + ".tome");
        setTextureName(StellarTome.MOD_ID + ":tome");
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            StellarTome.openScreen.accept(false);
        }
        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isRemote) {
            TomeData.normalize(stack);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        Map<String, ItemStack> books = TomeData.books(stack);
        if (books.isEmpty()) {
            tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("stellartome.tooltip.empty"));
            return;
        }
        tooltip.add(EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("stellartome.tooltip.count", books.size()));
        if (GuiScreen.isShiftKeyDown()) {
            for (ItemStack book : books.values()) {
                tooltip.add(EnumChatFormatting.DARK_PURPLE + " - " + EnumChatFormatting.RESET
                        + book.getDisplayName());
            }
        } else {
            tooltip.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("stellartome.tooltip.shift"));
        }
    }
}
