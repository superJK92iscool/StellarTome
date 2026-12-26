package stellartome.mc;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import stellartome.core.TomeAction;
import stellartome.core.client.Hover;

/** See selftest/README.md. */
public final class SelfTest {
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private static int step;
    private static int wait = 30;
    private static int ticks;
    private static int failures;
    /** How many of the given items should be addable, and how many books end up inside. */
    private static volatile int expected;
    private static int inside;
    private static BlockPos block;
    private static String lastScreen = "";

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    static void log(String text) {
        System.out.println("SELFTEST " + text);
    }

    static void check(String what, boolean ok) {
        log((ok ? "ok    " : "FAIL  ") + what);
        if (!ok) {
            failures++;
        }
    }

    public static void tick() {
        if (mc() == null || !BUSY.compareAndSet(false, true)) {
            return;
        }
        mc().execute(() -> {
            try {
                if (++ticks > 3000) {
                    log("FAIL  timed out in step " + step);
                    failures++;
                    finish();
                } else if (wait-- <= 0) {
                    run();
                }
            } catch (Throwable t) {
                log("FAIL  step " + step + " threw");
                t.printStackTrace(System.out);
                failures++;
                finish();
            } finally {
                BUSY.set(false);
            }
        });
    }

    private static void next(int pause) {
        step++;
        wait = pause;
    }

    private static void finish() {
        log(failures == 0 ? "PASSED" : "FAILED " + failures);
        mc().stop();
        step = 1000;
        wait = 1 << 30;
    }

    private static ItemStack held() {
        return mc().player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    private static ServerPlayer server() {
        return mc().getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    private static void onServer(Runnable task) {
        mc().getSingleplayerServer().executeBlocking(task);
    }

    private static void run() throws Exception {
        Screen screen = SelfTestCompat.screen(mc());
        String name = screen == null ? "none" : screen.getClass().getSimpleName();
        if (!name.equals(lastScreen)) {
            log("screen " + name);
            lastScreen = name;
        }
        switch (step) {
            case 0 -> {
                if (screen != null && SelfTestCompat.ready(mc()) && mc().level == null) {
                    log("creating a world");
                    SelfTestCompat.createWorld(mc(), screen);
                    next(20);
                }
            }
            case 1 -> {
                if (mc().level != null && mc().player != null && screen == null) {
                    next(30);
                }
            }
            case 2 -> {
                onServer(SelfTest::crafting);
                next(15);
            }
            case 3 -> {
                check("the tome reached the client with 3 books", TomeStacks.isTome(held())
                        && TomeStacks.books(held()).size() == 3);
                block = mc().player.blockPosition().above().relative(Direction.NORTH, 2);
                onServer(() -> {
                    for (int i = 0; i < 3; i++) {
                        SelfTestCompat.level(server()).setBlockAndUpdate(block.south(i),
                                (i == 0 ? Blocks.BOOKSHELF : Blocks.AIR).defaultBlockState());
                    }
                });
                look(180, 0);
                next(10);
            }
            case 4 -> {
                look(180, 0);
                mc().options.keyShift.setDown(true);
                next(5);
            }
            case 5 -> {
                log("yaw " + mc().player.getYRot() + ", pitch " + mc().player.getXRot() + ", at " + mc().player.position()
                        + ", bookshelf " + block + ", hit " + (mc().hitResult instanceof BlockHitResult found
                        ? found.getBlockPos() + " " + found.getType() : mc().hitResult));
                check("looking at the bookshelf", mc().hitResult instanceof BlockHitResult hit
                        && hit.getBlockPos().equals(block));
                InteractionResult result = mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(block), Direction.SOUTH, block, false));
                check("sneak + use on a block is taken by the tome", result.consumesAction());
                next(10);
            }
            case 6 -> {
                check("and doesn't open the screen", screen == null);
                SelfTestCompat.screenshot(mc());
                next(10);
            }
            case 7 -> {
                mc().options.keyShift.setDown(false);
                mc().gameMode.useItem(mc().player, InteractionHand.MAIN_HAND);
                next(10);
            }
            case 8 -> {
                check("using the tome opens the screen", screen != null);
                log("hovering " + Hover.firstBook());
                next(5);
            }
            case 9 -> {
                Hover.firstBook();
                SelfTestCompat.screenshot(mc());
                next(10);
            }
            case 10 -> {
                SelfTestCompat.setScreen(mc(), null);
                String key = TomeStacks.books(held()).keySet().iterator().next();
                log("turning into " + key);
                Hover.send(TomeAction.MORPH, key);
                next(10);
            }
            case 11 -> {
                check("turned into a book: " + held().getHoverName().getString(), TomeStacks.isTurned(held())
                        && TomeStacks.books(held()).size() == 2);
                look(180, -90);
                mc().options.keyShift.setDown(true);
                next(5);
            }
            case 12 -> {
                KeyMapping.click(InputConstants.getKey("key.mouse.left"));
                next(10);
            }
            case 13 -> {
                mc().options.keyShift.setDown(false);
                check("sneak + left-click on air turns it back", TomeStacks.isTome(held())
                        && TomeStacks.books(held()).size() == 3);
                Hover.send(TomeAction.EXTRACT, TomeStacks.books(held()).keySet().iterator().next());
                next(10);
            }
            case 14 -> {
                int count = 0;
                for (int i = 0; i < 36; i++) {
                    count += ModernTome.canStore(mc().player.getInventory().getItem(i)) ? 1 : 0;
                }
                check("taking a book out", TomeStacks.books(held()).size() == 2 && count == 1);
                Hover.send(TomeAction.ADD, addable().keySet().iterator().next());
                next(10);
            }
            case 15 -> {
                check("the add button puts it back", TomeStacks.books(held()).size() == 3 && addable().isEmpty());
                onServer(SelfTest::giveItems);
                mc().gameMode.useItem(mc().player, InteractionHand.MAIN_HAND);
                next(10);
            }
            case 16 -> {
                Hover.addMode();
                next(5);
            }
            case 17 -> {
                log("can be added: " + addable().keySet() + ", hovering " + Hover.firstBook());
                check("only what may be added is listed", addable().size() == expected
                        && Hover.entries() == expected);
                SelfTestCompat.screenshot(mc());
                next(10);
            }
            case 18 -> {
                SelfTestCompat.setScreen(mc(), null);
                addable().keySet().forEach(key -> Hover.send(TomeAction.ADD, key));
                next(10);
            }
            case 19 -> {
                inside = TomeStacks.books(held()).size();
                check("all of them were added: " + TomeStacks.books(held()), inside == 3 + expected
                        && addable().isEmpty());
                onServer(() -> {
                    var menu = server().containerMenu;
                    ItemStack before = server().getMainHandItem().copy();
                    server().containerMenu = ChestMenu.threeRows(1, server().getInventory());
                    ModernTome.handle(server(), TomeAction.EXTRACT, false,
                            TomeStacks.books(before).keySet().iterator().next());
                    server().containerMenu = menu;
                    check("nothing happens while a container is open",
                            ItemStack.matches(before, server().getMainHandItem()));
                });
                Hover.send(TomeAction.MORPH, TomeStacks.books(held()).keySet().iterator().next());
                next(10);
            }
            case 20 -> {
                check("turned again", TomeStacks.isTurned(held()));
                KeyMapping.click(InputConstants.getKey("key.keyboard.q"));
                next(5);
            }
            case 21 -> {
                onServer(() -> {
                    List<ItemEntity> items = SelfTestCompat.level(server()).getEntitiesOfClass(ItemEntity.class,
                            server().getBoundingBox().inflate(16));
                    check("a dropped book is the tome again", items.stream().anyMatch(item ->
                            TomeStacks.isTome(item.getItem()) && TomeStacks.books(item.getItem()).size() == inside));
                });
                next(5);
            }
            case 22 -> {
                onServer(() -> server().setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
                next(10);
            }
            case 23 -> {
                // Draws the player, which UniGUI crashes on without GuiRendererPipMixin on NeoForge 26.1.2 and 26.2.
                SelfTestCompat.setScreen(mc(),
                        new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc().player));
                next(15);
            }
            case 24 -> {
                check("the inventory screen opens", screen != null);
                SelfTestCompat.screenshot(mc());
                next(10);
            }
            case 25 -> finish();
            default -> {
            }
        }
    }

    private static Map<String, ItemStack> addable() {
        return ModernTome.addable(mc().player, held());
    }

    /** Fills the inventory with things to add, and some that may not be; more with Tinkers' Construct installed. */
    private static void giveItems() {
        List<ItemStack> give = new ArrayList<>(List.of(named(new ItemStack(Items.WRITTEN_BOOK), "Three"),
                new ItemStack(Items.IRON_SWORD), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.BREAD)));
        expected = 1;
        List<String> books = List.of("materials_and_you", "puny_smelting", "mighty_smelting", "tinkers_gadgetry",
                "fantastic_foundry", "encyclopedia");
        List<String> forced = List.of("silky_cloth");
        List<String> refused = List.of("smeltery_controller", "bacon");
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            String id = ModernTome.itemId(stack);
            String path = id.substring(id.indexOf(':') + 1);
            if (id.equals("silentgear:blueprint_package")) {
                log("should be refused: " + id);
                check("not by crafting: " + id, craft(new ItemStack(ModernTome.tome), stack).isEmpty());
                give.add(stack);
            }
            if (!id.startsWith("tconstruct:")) {
                continue;
            }
            if (books.contains(path)) {
                check("crafts into the tome: " + id, !craft(new ItemStack(ModernTome.tome), stack).isEmpty());
                expected++;
                give.add(stack);
            } else if (forced.contains(path)) {
                check("not by crafting: " + id, craft(new ItemStack(ModernTome.tome), stack).isEmpty());
                stack.setCount(5);
                expected++;
                give.add(stack);
            } else if (refused.contains(path)) {
                log("should be refused: " + id);
                give.add(stack);
            }
        }
        give.forEach(stack -> server().getInventory().add(stack));
    }

    private static void look(float yaw, float pitch) {
        mc().player.setYRot(yaw);
        mc().player.setXRot(pitch);
    }

    private static ItemStack craft(ItemStack... stacks) {
        List<ItemStack> grid = new ArrayList<>(List.of(stacks));
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        return SelfTestCompat.craft(SelfTestCompat.level(server()), grid);
    }

    private static ItemStack named(ItemStack stack, String title) {
        return SelfTestCompat.written(stack, title);
    }

    private static void crafting() {
        ItemStack tome = craft(new ItemStack(Items.BOOK), new ItemStack(Items.BOOKSHELF));
        if (ModernTome.itemId(tome).equals("eccentrictome:tome")) {
            log("Eccentric Tome's own recipe wins for book + bookshelf");
            tome = new ItemStack(ModernTome.tome);
        }
        check("book + bookshelf = tome", TomeStacks.isTome(tome));
        ItemStack one = named(new ItemStack(Items.WRITTEN_BOOK), "One");
        ItemStack two = named(new ItemStack(Items.WRITTEN_BOOK), "Two");
        ItemStack full = craft(tome, one, two, new ItemStack(Items.WRITABLE_BOOK));
        check("tome + 3 books", TomeStacks.isTome(full) && TomeStacks.books(full).size() == 3);
        check("a book can't go in twice", craft(full, one).isEmpty());
        check("a sword can't go in", craft(tome, new ItemStack(Items.IRON_SWORD)).isEmpty());

        ItemStack loaded = SelfTestCompat.roundTrip(full, SelfTestCompat.level(server()));
        check("saving and loading keeps the tome", ItemStack.matches(full, loaded));
        String key = TomeStacks.books(full).keySet().iterator().next();
        ItemStack turned = TomeStacks.turnInto(full, key);
        check("saving and loading keeps a turned tome", ItemStack.matches(turned,
                SelfTestCompat.roundTrip(turned, SelfTestCompat.level(server()))));
        check("turning back gives the same tome", ItemStack.matches(full, TomeStacks.revert(turned)));

        ItemStack akashic = SelfTestCompat.tagged("{\"akashictome:is_morphing\":1b,\"akashictome:definedMod\":\"botania\","
                + "\"akashictome:data\":{thaumcraft:{id:\"minecraft:written_book\",Count:1b}}}");
        ItemStack converted = craft(akashic);
        Map<String, ItemStack> books = TomeStacks.isTome(converted) ? TomeStacks.books(converted) : new TreeMap<>();
        check("converting an Akashic Tome: " + books, books.size() == 2);

        String two1 = "{\"0\":{id:\"minecraft:writable_book\",Count:1b},\"1\":{id:\"minecraft:book\",Count:1b}}";
        ItemStack old = craft(SelfTestCompat.tagged("{\"eccentrictome:is_tome\":1b,\"eccentrictome:version\":1,"
                + "\"eccentrictome:mods\":{botania:" + two1 + "}}"));
        check("converting an old Eccentric Tome: " + (TomeStacks.isTome(old) ? TomeStacks.books(old) : "nothing"),
                TomeStacks.isTome(old) && TomeStacks.books(old).size() == 3
                        && TomeStacks.books(old).values().stream().anyMatch(book ->
                                ItemStack.matches(book, new ItemStack(Items.ENCHANTED_BOOK))));
        try {
            eccentric(one, two);
        } catch (ClassNotFoundException e) {
            log("Eccentric Tome isn't installed");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        server().setItemInHand(InteractionHand.MAIN_HAND, full);
    }

    /** Makes, turns and empties a tome with the real mod's own code, then converts the results. */
    private static void eccentric(ItemStack one, ItemStack two) throws ReflectiveOperationException {
        Class<?> tomes;
        String[] names;
        try {
            tomes = Class.forName("website.eccentric.tome.Tomes");
            names = new String[] {"attach", "open"};
        } catch (ClassNotFoundException e) {
            tomes = Class.forName("website.eccentric.tome.core.TomeManager");
            names = new String[] {"addBookToTome", "selectBook"};
        }
        var attach = tomes.getMethod(names[0], ItemStack.class, ItemStack.class);
        var open = tomes.getMethod(names[1], ItemStack.class, String.class, int.class);
        ItemStack tome = null;
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (ModernTome.itemId(new ItemStack(item)).equals("eccentrictome:tome")) {
                tome = new ItemStack(item);
            }
        }
        ItemStack empty = craft(tome.copy());
        check("converting an empty Eccentric Tome", TomeStacks.isTome(empty) && TomeStacks.books(empty).isEmpty());
        for (ItemStack book : List.of(one, two, new ItemStack(Items.WRITABLE_BOOK))) {
            tome = (ItemStack) attach.invoke(null, tome, book.copy());
        }
        log("Eccentric Tome: " + SelfTestCompat.data(tome));
        ItemStack converted = craft(tome.copy());
        check("converting a real Eccentric Tome", sameBooks(converted, one, two));
        ItemStack turned = (ItemStack) open.invoke(null, tome.copy(), "minecraft", 0);
        log("turned: " + turned.getHoverName().getString() + " " + SelfTestCompat.data(turned));
        check("a turned one isn't a book to add", !ModernTome.canStore(turned) && !ModernTome.canStore(tome));
        check("converting a turned one", sameBooks(craft(turned.copy()), one, two));
        ItemStack stellar = craft(new ItemStack(Items.BOOK), new ItemStack(Items.BOOKSHELF));
        log("book + bookshelf with both mods: " + ModernTome.itemId(stellar));
        ItemStack mine = new ItemStack(ModernTome.tome);
        check("adding its books to a Stellar Tome", sameBooks(craft(mine, turned.copy()), one, two));
    }

    private static boolean sameBooks(ItemStack tome, ItemStack one, ItemStack two) {
        if (!TomeStacks.isTome(tome)) {
            return false;
        }
        List<ItemStack> books = new ArrayList<>(TomeStacks.books(tome).values());
        return books.size() == 3 && List.of(one, two, new ItemStack(Items.WRITABLE_BOOK)).stream().allMatch(wanted ->
                books.stream().anyMatch(book -> ItemStack.matches(book, wanted)));
    }
}
