package stellartome.network;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import stellartome.StellarTome;
import stellartome.TomeData;
import stellartome.core.BookRules;
import stellartome.core.TomeAction;

/** What the client asks the server to do with the held tome. */
public final class ActionMessage implements IMessage {
    public static final SimpleNetworkWrapper CHANNEL =
            NetworkRegistry.INSTANCE.newSimpleChannel(StellarTome.MOD_ID);
    /** Messages arrive on the network thread; the next server tick handles them. */
    private static final Queue<Runnable> PENDING = new ConcurrentLinkedQueue<>();

    private TomeAction action = TomeAction.REVERT;
    private String key = "";

    /** Used by the network code. */
    public ActionMessage() {
    }

    public ActionMessage(TomeAction action, String key) {
        this.action = action;
        this.key = key;
    }

    public static void init() {
        CHANNEL.registerMessage(Handler.class, ActionMessage.class, 0, Side.SERVER);
    }

    /** Every server tick. */
    public static void runPending() {
        for (Runnable task = PENDING.poll(); task != null; task = PENDING.poll()) {
            task.run();
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        action = TomeAction.byId(buffer.readByte());
        key = ByteBufUtils.readUTF8String(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(action.ordinal());
        ByteBufUtils.writeUTF8String(buffer, key);
    }

    private void handle(EntityPlayerMP player) {
        ItemStack stack = player.getHeldItem();
        // With a container open, the held item may be a backpack or the like whose contents are being changed.
        if (stack == null || player.openContainer != player.inventoryContainer) {
            return;
        }
        if (action == TomeAction.MORPH) {
            ItemStack book = TomeData.turnInto(stack, key);
            if (book != null) {
                hold(player, book);
            }
        } else if (action == TomeAction.EXTRACT && TomeData.isTome(stack)) {
            Map<String, ItemStack> books = TomeData.books(stack);
            ItemStack book = books.remove(key);
            if (book != null) {
                ItemStack rest = TomeData.one(stack);
                TomeData.setBooks(rest, books);
                hold(player, rest);
                if (!player.inventory.addItemStackToInventory(book)) {
                    player.dropPlayerItemWithRandomChoice(book, false);
                }
                player.inventoryContainer.detectAndSendChanges();
            }
        } else if (action == TomeAction.REVERT && TomeData.isTurned(stack)) {
            hold(player, TomeData.revert(stack));
        } else if (action == TomeAction.ADD && TomeData.isTome(stack)) {
            ItemStack book = TomeData.addable(player, stack).get(key);
            if (book != null) {
                Map<String, ItemStack> books = TomeData.books(stack);
                TomeData.put(books, null, book);
                ItemStack result = TomeData.one(stack);
                TomeData.setBooks(result, books);
                player.inventory.decrStackSize(BookRules.slotOf(key), 1);
                hold(player, result);
            }
        }
    }

    private static void hold(EntityPlayerMP player, ItemStack stack) {
        player.setCurrentItemOrArmor(0, stack);
        player.inventoryContainer.detectAndSendChanges();
    }

    /** Created by the network code. */
    public static final class Handler implements IMessageHandler<ActionMessage, IMessage> {
        @Override
        public IMessage onMessage(ActionMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            PENDING.add(() -> message.handle(player));
            return null;
        }
    }
}
