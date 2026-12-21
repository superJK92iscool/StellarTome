package stellartome;

import stellartome.network.MessageTomeAction;
import stellartome.network.TomeNetwork;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = StellarTome.MOD_ID)
public final class TomeEvents {
    private TomeEvents() {
    }

    /** Sneak + left-click on air turns a morphed tome back into the tome. Fired on the client only. */
    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (event.getEntityPlayer().isSneaking() && TomeData.isMorphed(event.getItemStack())) {
            TomeNetwork.CHANNEL.sendToServer(
                    new MessageTomeAction(MessageTomeAction.Action.REVERT, event.getHand(), ""));
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (!TomeConfig.revertOnDrop) {
            return;
        }
        EntityItem entity = event.getEntityItem();
        ItemStack stack = entity.getItem();
        if (TomeData.isMorphed(stack)) {
            entity.setItem(TomeData.revert(stack));
        }
    }
}
