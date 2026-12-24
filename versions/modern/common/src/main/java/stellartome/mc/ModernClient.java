package stellartome.mc;

import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.screen.UniHudRender;
import dev.sixik.unigui.api.screen.UniRenderLayer;
import dev.sixik.unigui.backend.minecraft_impl.MinecraftGuiRenderBackend;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import stellartome.core.TomeAction;
import stellartome.core.WikiLinks;
import stellartome.core.client.ClientPlatform;
import stellartome.core.client.HintWidget;
import stellartome.core.client.TomeClient;

/** The client side for Minecraft 1.20.1 and newer. Loaders provide the two things they do differently. */
public final class ModernClient implements ClientPlatform {
    /** Sends an action to the server. */
    public interface Sender {
        void send(TomeAction action, boolean offHand, String key);
    }

    private static boolean hudRegistered;

    private final Sender sender;
    private final Function<String, String> modNames;
    /** Set whenever UniGUI's HUD is drawn. Only Forge 1.20.1 needs it, and resets it. */
    boolean hudDrawn;

    private ModernClient(Sender sender, Function<String, String> modNames) {
        this.sender = sender;
        this.modNames = modNames;
    }

    /** @param modNames a mod's display name by id, or null if it isn't installed */
    public static ModernClient init(Sender sender, Function<String, String> modNames) {
        ModernClient client = new ModernClient(sender, modNames);
        TomeClient.init(client);
        ModernTome.openScreen = TomeClient::openScreen;
        ModernTome.showLinks = TomeClient::showLinks;
        return client;
    }

    /** End of every client tick. */
    public void tick() {
        if (!hudRegistered) {
            // On the first tick, so UniGUI's client side is surely set up whatever the mod order.
            hudRegistered = true;
            UniHudRender.register(new UniRenderLayer(new HintWidget()), ignored -> hudDrawn = true, 40);
        }
        TomeClient.tick();
    }

    /** Left-click on air: sneaking turns a book back into the tome. */
    public void leftClickEmpty() {
        ItemStack held = (ItemStack) held(false);
        if (held != null && mc().player.isShiftKeyDown() && TomeStacks.isTurned(held)) {
            sender.send(TomeAction.REVERT, false, "");
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    @Override
    public Object held(boolean offHand) {
        if (mc().player == null) {
            return null;
        }
        ItemStack stack = mc().player.getItemInHand(offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return stack.isEmpty() ? null : stack;
    }

    @Override
    public boolean isTome(Object stack) {
        return TomeStacks.isTome((ItemStack) stack);
    }

    @Override
    public boolean isTurned(Object stack) {
        return TomeStacks.isTurned((ItemStack) stack);
    }

    @Override
    public String turnedKey(Object stack) {
        return TomeStacks.turnedKey((ItemStack) stack);
    }

    @Override
    public Map<String, Object> books(Object stack) {
        return new TreeMap<>(TomeStacks.books((ItemStack) stack));
    }

    @Override
    public Map<String, Object> addable(Object tome) {
        return mc().player == null ? Map.of() : new TreeMap<>(ModernTome.addable(mc().player, (ItemStack) tome));
    }

    @Override
    public Set<String> modsOf(String key, Object book) {
        return ModernTome.modsOf(key, (ItemStack) book);
    }

    @Override
    public String name(Object stack) {
        return ((ItemStack) stack).getHoverName().getString();
    }

    @Override
    public String modNameOf(Object stack) {
        return modName(ModernTome.modOf((ItemStack) stack));
    }

    @Override
    public String modName(String modId) {
        String name = modNames.apply(modId);
        return name == null ? modId : name;
    }

    @Override
    public Object copy(Object stack) {
        return ((ItemStack) stack).copy();
    }

    @Override
    public boolean same(Object a, Object b) {
        return ItemStack.matches((ItemStack) a, (ItemStack) b);
    }

    @Override
    public void drawItem(RenderContext context, Object stack, float x, float y) {
        context.custom(backend -> {
            if (backend instanceof MinecraftGuiRenderBackend minecraft) {
                minecraft.renderItemPreview((ItemStack) stack, x, y, 16f, 1f, false);
            }
        });
    }

    @Override
    public void drawTooltip(RenderContext context, Object stack, float mouseX, float mouseY, float width,
            float height) {
        context.custom(backend -> {
            if (backend instanceof MinecraftGuiRenderBackend minecraft) {
                minecraft.renderVanillaItemTooltip((ItemStack) stack, mouseX, mouseY);
            }
        });
    }

    @Override
    public boolean shiftDown() {
        return Compat.shiftDown();
    }

    @Override
    public void clickSound() {
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public void send(TomeAction action, boolean offHand, String key) {
        sender.send(action, offHand, key);
    }

    @Override
    public void chat(List<List<WikiLinks.Part>> lines) {
        for (List<WikiLinks.Part> line : lines) {
            MutableComponent message = Component.empty();
            for (WikiLinks.Part part : line) {
                if (!message.getSiblings().isEmpty()) {
                    message.append("  ");
                }
                message.append(part.url() == null
                        ? Component.literal(part.text()).withStyle(net.minecraft.ChatFormatting.GRAY)
                        : Compat.link("[" + part.text() + "]", part.url()));
            }
            Compat.chat(mc().player, message);
        }
    }

    @Override
    public Target target() {
        HitResult hit = mc().hitResult;
        if (mc().level == null || !(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        Block target = mc().level.getBlockState(block.getBlockPos()).getBlock();
        return new Target(BuiltInRegistries.BLOCK.getKey(target).getNamespace(), target.getName().getString());
    }

    @Override
    public boolean showHud() {
        return mc().level != null && mc().player != null && Compat.hudVisible(mc());
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.get(key, args);
    }
}
