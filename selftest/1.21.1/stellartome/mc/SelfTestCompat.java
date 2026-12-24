package stellartome.mc;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

final class SelfTestCompat {
    static Screen screen(Minecraft mc) {
        return mc.screen;
    }

    static void setScreen(Minecraft mc, Screen screen) {
        mc.setScreen(screen);
    }

    static boolean ready(Minecraft mc) {
        return mc.getOverlay() == null;
    }

    static ServerLevel level(ServerPlayer player) {
        return player.serverLevel();
    }

    static void screenshot(Minecraft mc) {
        Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), text -> SelfTest.log(text.getString()));
    }

    static void createWorld(Minecraft mc, Screen screen) {
        mc.createWorldOpenFlows().createFreshLevel("selftest", new LevelSettings("selftest", GameType.CREATIVE, false,
                Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(1, false, false), WorldPresets::createNormalWorldDimensions, screen);
    }

    static ItemStack craft(ServerLevel level, List<ItemStack> stacks) {
        CraftingInput input = CraftingInput.of(3, 3, stacks);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    static ItemStack written(ItemStack stack, String title) {
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(title), "test", 0, List.of(), true));
        return stack;
    }

    static ItemStack roundTrip(ItemStack stack, ServerLevel level) {
        RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag saved = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
        SelfTest.log("saved as " + saved);
        return ItemStack.CODEC.parse(ops, saved).getOrThrow();
    }

    /** An enchanted book with this NBT (in custom_data on versions with components). */
    static ItemStack tagged(String nbt) {
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        try {
            CompoundTag tag = TagParser.parseTag(nbt);
            CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return stack;
    }

    static String data(ItemStack stack) {
        return String.valueOf(stack.getComponentsPatch());
    }
}
