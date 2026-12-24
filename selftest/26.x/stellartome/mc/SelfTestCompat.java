package stellartome.mc;

import java.io.File;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

final class SelfTestCompat {
    /** Some of these moved between 26.1.2 and 26.3; the names are real at runtime, so reflection can find them. */
    private static Object call(Object on, String... names) {
        for (String name : names) {
            try {
                Object target = on;
                for (String part : name.split("\\.")) {
                    try {
                        target = target.getClass().getField(part).get(target);
                    } catch (NoSuchFieldException e) {
                        target = target.getClass().getMethod(part).invoke(target);
                    }
                }
                return target;
            } catch (NoSuchMethodException e) {
                // try the next one
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("none of " + List.of(names));
    }

    static Screen screen(Minecraft mc) {
        try {
            return (Screen) mc.getClass().getField("screen").get(mc);
        } catch (ReflectiveOperationException e) {
            return (Screen) call(mc, "gui.screen");
        }
    }

    static void setScreen(Minecraft mc, Screen screen) {
        try {
            try {
                mc.getClass().getMethod("setScreen", Screen.class).invoke(mc, screen);
            } catch (NoSuchMethodException e) {
                mc.gui.getClass().getMethod("setScreen", Screen.class).invoke(mc.gui, screen);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean ready(Minecraft mc) {
        return call(mc, "getOverlay", "gui.overlay") == null;
    }

    static ServerLevel level(ServerPlayer player) {
        return player.level();
    }

    static void screenshot(Minecraft mc) {
        try {
            for (Method method : Screenshot.class.getMethods()) {
                if (method.getName().equals("grab") && method.getParameterCount() == 3
                        && method.getParameterTypes()[0] == File.class) {
                    Consumer<Component> log = text -> SelfTest.log(text.getString());
                    method.invoke(null, mc.gameDirectory, call(mc, "getMainRenderTarget", "gameRenderer.mainRenderTarget",
                            "gameRenderer.getMainRenderTarget"), log);
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void createWorld(Minecraft mc, Screen screen) {
        mc.createWorldOpenFlows().createFreshLevel("selftest", new LevelSettings("selftest", GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(1, false, false), WorldPresets::createNormalWorldDimensions, screen);
    }

    static ItemStack craft(ServerLevel level, List<ItemStack> stacks) {
        CraftingInput input = CraftingInput.of(3, 3, stacks);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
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
            CompoundTag tag = TagParser.parseCompoundFully(nbt);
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
