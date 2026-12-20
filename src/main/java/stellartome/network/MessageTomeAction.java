package stellartome.network;

import stellartome.TomeData;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Client to server: something to do with the tome in the player's hand.
 */
public class MessageTomeAction implements IMessage {
    public enum Action {
        /** Turn the tome into the book at the index. */
        MORPH,
        /** Take the book at the index out of the tome and give it to the player. */
        EXTRACT,
        /** Turn a morphed tome back into the tome. */
        REVERT
    }

    private Action action = Action.REVERT;
    private EnumHand hand = EnumHand.MAIN_HAND;
    private int index;

    public MessageTomeAction() {
    }

    public MessageTomeAction(Action action, EnumHand hand, int index) {
        this.action = action;
        this.hand = hand;
        this.index = index;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int a = buf.readByte();
        action = a >= 0 && a < Action.values().length ? Action.values()[a] : Action.REVERT;
        hand = buf.readByte() == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        index = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        buf.writeByte(hand == EnumHand.OFF_HAND ? 1 : 0);
        buf.writeInt(index);
    }

    public static class Handler implements IMessageHandler<MessageTomeAction, IMessage> {
        @Override
        public IMessage onMessage(MessageTomeAction message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> handle(player, message));
            return null;
        }

        private static void handle(EntityPlayerMP player, MessageTomeAction message) {
            ItemStack stack = player.getHeldItem(message.hand);
            switch (message.action) {
                case MORPH -> {
                    if (TomeData.isTome(stack) || TomeData.isMorphed(stack)) {
                        ItemStack morphed = TomeData.morph(stack, message.index);
                        if (!morphed.isEmpty()) {
                            player.setHeldItem(message.hand, morphed);
                        }
                    }
                }
                case EXTRACT -> {
                    if (TomeData.isTome(stack) && !TomeData.isMorphed(stack)) {
                        List<ItemStack> books = TomeData.getBooks(stack);
                        if (message.index >= 0 && message.index < books.size()) {
                            ItemStack book = books.remove(message.index);
                            ItemStack tome = stack.copy();
                            TomeData.setBooks(tome, books);
                            player.setHeldItem(message.hand, tome);
                            ItemHandlerHelper.giveItemToPlayer(player, book);
                        }
                    }
                }
                case REVERT -> {
                    if (TomeData.isMorphed(stack)) {
                        player.setHeldItem(message.hand, TomeData.revert(stack));
                    }
                }
            }
        }
    }
}
