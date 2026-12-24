package stellartome.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Calls that differ inside the 26.x line: Minecraft 26.2. */
final class VersionCompat {
    private VersionCompat() {
    }

    static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }

    static boolean hudVisible(Minecraft mc) {
        return mc.gui.screen() == null && !mc.gui.hud.isHidden();
    }
}
