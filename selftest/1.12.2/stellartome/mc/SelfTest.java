package stellartome.mc;

import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import stellartome.TomeData;
import stellartome.core.TomeAction;
import stellartome.core.client.Hover;

/** See selftest/README.md. */
public final class SelfTest {
    private static final ConcurrentLinkedQueue<Runnable> CLIENT = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<Runnable> SERVER = new ConcurrentLinkedQueue<>();
    private static boolean registered;
    private static int step;
    private static int wait = 30;
    private static int ticks;
    private static int failures;
    private static int bx;
    private static int by;
    private static int bz;
    private static String lastScreen = "";

    /** Runs queued work on the game's own threads. */
    public static final class Ticker {
        @SubscribeEvent
        public void onClient(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                drain(CLIENT);
            }
        }

        @SubscribeEvent
        public void onServer(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                drain(SERVER);
            }
        }

        private static void drain(ConcurrentLinkedQueue<Runnable> queue) {
            for (Runnable task = queue.poll(); task != null; task = queue.poll()) {
                task.run();
            }
        }
    }

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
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
        if (mc() == null) {
            return;
        }
        if (!registered) {
            registered = true;
            FMLCommonHandler.instance().bus().register(new Ticker());
        }
        if (!CLIENT.isEmpty()) {
            return;
        }
        CLIENT.add(() -> {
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
            }
        });
    }

    private static void next(int pause) {
        step++;
        wait = pause;
    }

    private static void finish() {
        log(failures == 0 ? "PASSED" : "FAILED " + failures);
        mc().shutdown();
        step = 1000;
        wait = 1 << 30;
    }

    private static void onServer(Runnable task) {
        SERVER.add(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                check("server task: " + t, false);
                t.printStackTrace(System.out);
            }
        });
    }

    private static void run() throws Exception {
        GuiScreen screen = mc().currentScreen;
        String name = screen == null ? "none" : screen.getClass().getName();
        if (!name.equals(lastScreen)) {
            log("screen " + name);
            lastScreen = name;
        }
        switch (step) {
            case 0 -> {
                if (screen != null && mc().world == null) {
                    log("creating a world");
                    mc().launchIntegratedServer("selftest", "selftest", new WorldSettings(1L, GameType.CREATIVE,
                            false, false, WorldType.FLAT));
                    next(20);
                }
            }
            case 1 -> {
                if (mc().world != null && mc().player != null && screen == null) {
                    next(30);
                }
            }
            case 2 -> {
                onServer(SelfTest::crafting);
                next(15);
            }
            case 3 -> {
                check("the tome reached the client with 3 books", TomeData.isTome(held())
                        && books(held()).size() == 3);
                bx = (int) Math.floor(mc().player.posX);
                by = (int) Math.floor(mc().player.posY + 0.1) + 1;
                bz = (int) Math.floor(mc().player.posZ) - 2;
                onServer(() -> place(bx, by, bz));
                look(180, 0);
                next(10);
            }
            case 4 -> {
                look(180, 0);
                sneak(true);
                next(8);
            }
            case 5 -> {
                check("looking at the bookshelf", looksAtBlock());
                click(mc().gameSettings.keyBindUseItem);
                next(15);
            }
            case 6 -> {
                check("sneak + use on a block doesn't open the screen", screen == null);
                screenshot();
                next(10);
            }
            case 7 -> {
                sneak(false);
                look(180, -90);
                next(8);
            }
            case 8 -> {
                click(mc().gameSettings.keyBindUseItem);
                next(15);
            }
            case 9 -> {
                check("using the tome opens the screen", mc().currentScreen != null);
                log("hovering " + Hover.firstBook());
                next(5);
            }
            case 10 -> {
                Hover.firstBook();
                screenshot();
                next(10);
            }
            case 11 -> {
                mc().displayGuiScreen(null);
                Hover.send(TomeAction.MORPH, books(held()).keySet().iterator().next());
                next(15);
            }
            case 12 -> {
                check("turned into a book: " + held().getDisplayName(), TomeData.isMorphed(held())
                        && books(held()).size() == 2);
                look(180, -90);
                sneak(true);
                next(8);
            }
            case 13 -> {
                leftClickAir();
                next(15);
            }
            case 14 -> {
                sneak(false);
                check("sneak + left-click on air turns it back", TomeData.isTome(held())
                        && books(held()).size() == 3);
                Hover.send(TomeAction.EXTRACT, books(held()).keySet().iterator().next());
                next(15);
            }
            case 15 -> {
                int count = 0;
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = mc().player.inventory.getStackInSlot(i);
                    count += stack != null && TomeData.canStore(stack) ? 1 : 0;
                }
                check("taking a book out", books(held()).size() == 2 && count == 1);
                Hover.send(TomeAction.ADD, addable().keySet().iterator().next());
                next(15);
            }
            case 16 -> {
                check("the add button puts it back", books(held()).size() == 3 && addable().isEmpty());
                onServer(() -> {
                    for (ItemStack stack : new ItemStack[] {new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.IRON_SWORD),
                            new ItemStack(Items.BREAD)}) {
                        player().inventory.addItemStackToInventory(stack);
                    }
                    ItemStack three = new ItemStack(Items.WRITTEN_BOOK);
                    three.setTagCompound(new NBTTagCompound());
                    three.getTagCompound().setString("title", "Three");
                    three.getTagCompound().setString("author", "test");
                    player().inventory.addItemStackToInventory(three);
                });
                look(180, -90);
                next(8);
            }
            case 17 -> {
                click(mc().gameSettings.keyBindUseItem);
                next(15);
            }
            case 18 -> {
                Hover.addMode();
                next(5);
            }
            case 19 -> {
                log("can be added: " + addable().keySet() + ", hovering " + Hover.firstBook());
                check("only what may be added is listed", addable().size() == 1 && Hover.entries() == 1);
                screenshot();
                Hover.send(TomeAction.ADD, addable().keySet().iterator().next());
                next(15);
            }
            case 20 -> {
                mc().displayGuiScreen(null);
                check("it was added", books(held()).size() == 4 && addable().isEmpty());
                Hover.send(TomeAction.MORPH, books(held()).keySet().iterator().next());
                next(15);
            }
            case 21 -> {
                check("turned again", TomeData.isMorphed(held()));
                click(mc().gameSettings.keyBindDrop);
                next(8);
            }
            case 22 -> {
                onServer(() -> {
                    boolean found = false;
                    for (Object entity : player().world.loadedEntityList) {
                        if (entity instanceof EntityItem item) {
                            ItemStack stack = item.getItem();
                            found |= TomeData.isTome(stack) && books(stack).size() == 4;
                        }
                    }
                    check("a dropped book is the tome again", found);
                });
                next(10);
            }
            case 23 -> finish();
            default -> {
            }
        }
    }

    private static Map<String, ItemStack> addable() {
        return TomeData.addable(mc().player, held());
    }

    private static void look(float yaw, float pitch) {
        mc().player.rotationYaw = yaw;
        mc().player.rotationPitch = pitch;
    }

    private static void sneak(boolean down) {
        KeyBinding.setKeyBindState(mc().gameSettings.keyBindSneak.getKeyCode(), down);
    }

    private static void click(KeyBinding key) {
        KeyBinding.onTick(key.getKeyCode());
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.areItemStacksEqual(a, b);
    }

    private static ItemStack written(String title) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("title", title);
        tag.setString("author", "test");
        stack.setTagCompound(tag);
        return stack;
    }

    private static void crafting() {
        ItemStack tome = craft(new ItemStack(Items.BOOK), new ItemStack(Blocks.BOOKSHELF));
        check("book + bookshelf = tome", TomeData.isTome(tome));
        ItemStack one = written("One");
        ItemStack full = craft(tome, one, written("Two"), new ItemStack(Items.WRITABLE_BOOK));
        check("tome + 3 books", TomeData.isTome(full) && books(full).size() == 3);
        check("a book can't go in twice", empty(craft(full, one)));
        check("a sword can't go in", empty(craft(tome, new ItemStack(Items.IRON_SWORD))));

        check("saving and loading keeps the tome", same(full, roundTrip(full)));
        ItemStack turned = TomeData.morph(full, books(full).keySet().iterator().next());
        check("saving and loading keeps a turned tome", same(turned, roundTrip(turned)));
        check("turning back gives the same tome", same(full, TomeData.revert(turned)));

        ItemStack akashic = new ItemStack(Items.ENCHANTED_BOOK);
        try {
            akashic.setTagCompound(JsonToNBT.getTagFromJson("{\"akashictome:is_morphing\":1b,\"akashictome:definedMod\":\"botania\","
                    + "\"akashictome:data\":{thaumcraft:{id:\"minecraft:written_book\",Count:1b}}}"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        ItemStack converted = craft(akashic);
        check("converting an Akashic Tome", TomeData.isTome(converted) && books(converted).size() == 2);
        player().inventory.currentItem = 0;
        player().inventory.setInventorySlotContents(0, full);
    }

    private static ItemStack craft(ItemStack... stacks) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            grid.setInventorySlotContents(i, stacks[i]);
        }
        return CraftingManager.findMatchingResult(grid, player().world);
    }

    private static Map<String, ItemStack> books(ItemStack stack) {
        return TomeData.getBookMap(stack);
    }

    private static boolean empty(ItemStack stack) {
        return stack.isEmpty();
    }

    private static ItemStack held() {
        return mc().player.getHeldItemMainhand();
    }

    private static EntityPlayerMP player() {
        return mc().getIntegratedServer().getPlayerList().getPlayers().get(0);
    }

    private static ItemStack roundTrip(ItemStack stack) {
        return new ItemStack(stack.writeToNBT(new NBTTagCompound()));
    }

    private static void place(int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            player().world.setBlockState(new BlockPos(x, y, z + i),
                    (i == 0 ? Blocks.BOOKSHELF : Blocks.AIR).getDefaultState());
        }
    }

    private static boolean looksAtBlock() {
        return mc().objectMouseOver != null && new BlockPos(bx, by, bz).equals(mc().objectMouseOver.getBlockPos());
    }

    private static void leftClickAir() {
        click(mc().gameSettings.keyBindAttack);
    }

    private static void screenshot() {
        log(ScreenShotHelper.saveScreenshot(mc().gameDir, mc().displayWidth, mc().displayHeight,
                mc().getFramebuffer()).getUnformattedText());
    }
}
