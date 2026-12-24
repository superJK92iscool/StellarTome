package stellartome;

import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import stellartome.core.BookRules;
import stellartome.core.TomeSettings;

/**
 * Sneak + right-click a block with the tome to switch to the book for that block's mod. With no such book, the client
 * offers guide links instead (see the client proxy).
 *
 * <p>A book counts as being for a mod when the mod is the book's key without trailing digits ({@code rftools1} is
 * for {@code rftools}), the mod that made the book item ({@code Item#getCreatorModId}, so a Patchouli book counts for
 * the mod it documents), or the namespace of the book's item id. Mod ids go through the alias list first.
 */
public final class BlockLookup {
    private BlockLookup() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!TomeSettings.blockLookup) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        if (!player.isSneaking() || (!TomeData.isTome(held) && !TomeData.isMorphed(held))) {
            return;
        }
        IBlockState state = event.getWorld().getBlockState(event.getPos());
        ResourceLocation blockId = state.getBlock().getRegistryName();
        if (blockId == null) {
            return;
        }
        if ("minecraft".equals(blockId.getNamespace())) {
            // Vanilla blocks never switch books (a written book would match them all); they get a wiki link.
            if (TomeData.isTome(held)) {
                event.setCanceled(true);
                event.setCancellationResult(EnumActionResult.SUCCESS);
                if (event.getWorld().isRemote) {
                    showLinks(blockId, state);
                }
            }
            return;
        }
        String mod = BookRules.canonical(blockId.getNamespace());
        String key = bookKeyFor(held, mod);
        if (key != null) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (!event.getWorld().isRemote) {
                ItemStack morphed = TomeData.morph(held, key);
                if (!morphed.isEmpty()) {
                    String bookName = TomeData.getBookMap(TomeData.isMorphed(held) ? TomeData.revert(held) : held)
                            .get(key).getDisplayName();
                    player.setHeldItem(event.getHand(), morphed);
                    player.sendStatusMessage(new TextComponentTranslation("stellartome.message.switched",
                            new TextComponentString(bookName).setStyle(
                                    new Style().setColor(TextFormatting.LIGHT_PURPLE))),
                            true);
                }
            }
        } else if (TomeData.isTome(held)) {
            // No book for this mod: offer guide links. A turned tome is left alone so the book can use the click.
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (event.getWorld().isRemote) {
                showLinks(blockId, state);
            }
        }
    }

    /** Client only. */
    private static void showLinks(ResourceLocation blockId, IBlockState state) {
        StellarTome.showLinks.accept(blockId.getNamespace(), state.getBlock().getLocalizedName());
    }

    /**
     * The key of the book the tome should switch to for {@code mod}, or null if there is none or the turned tome
     * already is a book for it.
     */
    @Nullable
    public static String bookKeyFor(ItemStack held, String mod) {
        if (TomeData.isMorphed(held)) {
            String currentKey = held.getTagCompound().getString(TomeData.TAG_DEFINED_MOD);
            if (modsOf(currentKey, held).contains(mod)) {
                return null;
            }
        }
        return findBookKey(TomeData.getBookMap(held), mod);
    }

    /** The first key (in key order) whose book is for {@code mod}, or null. */
    @Nullable
    public static String findBookKey(Map<String, ItemStack> books, String mod) {
        return BookRules.findBook(books, mod, BlockLookup::modsOf);
    }

    /** The mods a stored book counts as being for (after aliases). */
    public static Set<String> modsOf(String key, ItemStack book) {
        String creator = null;
        try {
            creator = book.getItem().getCreatorModId(book);
        } catch (RuntimeException ignored) {
            // some items can't tell
        }
        ResourceLocation id = book.getItem().getRegistryName();
        return BookRules.modsOf(key, creator, id == null ? null : id.toString());
    }
}
