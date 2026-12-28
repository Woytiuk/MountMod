package com.example.mountmod.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.example.mountmod.DonkeyMenu;
import com.example.mountmod.MountMod;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Left out of the released jar, see build.gradle. */
@EventBusSubscriber(modid = MountMod.MODID)
final class DonkeyMenuTests {
    private static final int INV = InventoryMenu.INV_SLOT_START;
    private static final int HOTBAR = InventoryMenu.USE_ROW_SLOT_START;
    private static final int INV_END = InventoryMenu.USE_ROW_SLOT_END;
    private static final int GRID = InventoryMenu.CRAFT_SLOT_START;
    private static final int CHEST = DonkeyMenu.CHEST_START;

    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        TESTS.put("only_donkeys_and_mules_use_the_new_menu", DonkeyMenuTests::onlyDonkeysAndMules);
        TESTS.put("opens_while_riding", DonkeyMenuTests::opensWhileRiding);
        TESTS.put("shift_click_equips", DonkeyMenuTests::shiftClickEquips);
        TESTS.put("shift_click_moves_to_and_from_chest", DonkeyMenuTests::shiftClickChest);
        TESTS.put("shift_click_without_chest", DonkeyMenuTests::shiftClickWithoutChest);
        TESTS.put("shift_click_keeps_every_item", DonkeyMenuTests::shiftClickKeepsEveryItem);
        TESTS.put("shift_click_crafts", DonkeyMenuTests::shiftClickCrafts);
        TESTS.put("shift_click_craft_with_little_room", DonkeyMenuTests::shiftClickCraftWithLittleRoom);
        TESTS.put("closing_returns_grid_and_cursor", DonkeyMenuTests::closingReturnsItems);
        TESTS.put("closing_with_full_inventory_drops_grid", DonkeyMenuTests::closingWhenFull);
        TESTS.put("losing_the_chest_closes_the_menu", DonkeyMenuTests::losingChest);
        TESTS.putAll(MountEnchantmentTests.TESTS);
        TESTS.putAll(HappyGhastTests.TESTS);
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach((name, test) -> helper.register(id(name), test)));
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 20, 0, true))));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MountMod.MODID, path);
    }

    private static void onlyDonkeysAndMules(GameTestHelper helper) {
        withPlayer(helper, player -> {
            openInventory(helper, player, EntityTypes.DONKEY, true);
            helper.assertTrue(player.containerMenu instanceof DonkeyMenu, "donkey should open the new menu");
            openInventory(helper, player, EntityTypes.MULE, true);
            helper.assertTrue(player.containerMenu instanceof DonkeyMenu, "mule should open the new menu");
            openInventory(helper, player, EntityTypes.HORSE, false);
            helper.assertTrue(player.containerMenu instanceof HorseInventoryMenu, "horse should keep the vanilla menu");
            openInventory(helper, player, EntityTypes.LLAMA, true);
            helper.assertTrue(player.containerMenu instanceof HorseInventoryMenu, "llama should keep the vanilla menu");
            openInventory(helper, player, EntityTypes.CAMEL, false);
            helper.assertTrue(player.containerMenu instanceof HorseInventoryMenu, "camel should keep the vanilla menu");
        });
    }

    private static void opensWhileRiding(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            for (EntityType<? extends AbstractHorse> type : List.of(EntityTypes.DONKEY, EntityTypes.MULE)) {
                AbstractHorse mount = spawnMount(helper, type, true);
                helper.assertTrue(player.startRiding(mount), "player should be riding");
                // What the client sends when the inventory key is pressed on a mount.
                player.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.OPEN_INVENTORY));
                helper.assertTrue(player.containerMenu instanceof DonkeyMenu, "riding should open the new menu");
                DonkeyMenu menu = (DonkeyMenu) player.containerMenu;
                helper.assertTrue(menu.mount == mount, "menu should belong to the ridden mount");
                helper.assertTrue(menu.stillValid(player), "menu should stay open while riding");

                set(menu, INV, Items.DIRT, 64);
                shiftClick(menu, player, INV);
                expect(helper, menu, CHEST, Items.DIRT, 64);
                set(menu, GRID, Items.OAK_LOG, 3);
                player.closeContainer();
                helper.assertValueEqual(player.getInventory().countItem(Items.OAK_LOG), 3, "logs");
                helper.assertTrue(player.getVehicle() == mount, "closing the menu should not dismount");
                player.getInventory().clearContent();
                player.stopRiding();
            }
        });
    }

    private static void shiftClickEquips(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            Item[] items = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.SHIELD, Items.SADDLE};
            int[] targets = {5, 6, 7, 8, InventoryMenu.SHIELD_SLOT, DonkeyMenu.SADDLE_SLOT};
            for (int i = 0; i < items.length; i++) {
                set(menu, INV + i, items[i], 1);
                shiftClick(menu, player, INV + i);
                expect(helper, menu, targets[i], items[i], 1);
                expectEmpty(helper, menu, INV + i);
            }
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "helmet should be worn");
            helper.assertTrue(menu.mount.isSaddled(), "donkey should be saddled");

            // With the slot taken, a second helmet goes to the chest instead.
            set(menu, INV, Items.IRON_HELMET, 1);
            shiftClick(menu, player, INV);
            expect(helper, menu, CHEST, Items.IRON_HELMET, 1);

            for (int target : targets) {
                shiftClick(menu, player, target);
                expectEmpty(helper, menu, target);
            }
            helper.assertFalse(menu.mount.isSaddled(), "donkey should no longer be saddled");
        });
    }

    private static void shiftClickChest(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            helper.assertValueEqual(menu.slots.size() - CHEST, 15, "chest slots");
            set(menu, INV, Items.DIRT, 64);
            shiftClick(menu, player, INV);
            expect(helper, menu, CHEST, Items.DIRT, 64);
            expectEmpty(helper, menu, INV);

            shiftClick(menu, player, CHEST);
            expect(helper, menu, INV_END - 1, Items.DIRT, 64);
            expectEmpty(helper, menu, CHEST);

            // A full chest falls back to moving between the inventory and the hotbar.
            fill(menu, CHEST, menu.slots.size(), Items.STONE);
            shiftClick(menu, player, INV_END - 1);
            expect(helper, menu, INV, Items.DIRT, 64);
            shiftClick(menu, player, INV);
            expect(helper, menu, HOTBAR, Items.DIRT, 64);
        });
    }

    private static void shiftClickWithoutChest(GameTestHelper helper) {
        withDonkey(helper, false, (player, menu) -> {
            helper.assertValueEqual(menu.slots.size(), CHEST, "slot count");
            set(menu, INV, Items.DIRT, 64);
            shiftClick(menu, player, INV);
            expect(helper, menu, HOTBAR, Items.DIRT, 64);
            expectEmpty(helper, menu, INV);
        });
    }

    /** Shift-clicks every slot in turn, with the destinations empty, nearly full and full. */
    private static void shiftClickKeepsEveryItem(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            Item[] items = {Items.DIRT, Items.CARVED_PUMPKIN, Items.EGG, Items.SHIELD, Items.SADDLE, Items.IRON_HELMET, Items.BUNDLE};
            for (Item item : items) {
                for (int free = 0; free < 3; free++) {
                    for (int slotIndex = GRID; slotIndex < menu.slots.size(); slotIndex++) {
                        menu.slots.forEach(slot -> slot.set(ItemStack.EMPTY));
                        if (free < 2) {
                            fill(menu, INV, INV_END, Items.STONE);
                            fill(menu, CHEST, menu.slots.size(), Items.STONE);
                        }
                        if (free == 1 && item.getDefaultMaxStackSize() > 1) {
                            set(menu, INV + 1, item, item.getDefaultMaxStackSize() - 1);
                            set(menu, HOTBAR + 1, item, item.getDefaultMaxStackSize() - 1);
                            set(menu, CHEST + 1, item, item.getDefaultMaxStackSize() - 1);
                        }
                        Slot slot = menu.getSlot(slotIndex);
                        ItemStack stack = new ItemStack(item, item.getDefaultMaxStackSize());
                        slot.set(ItemStack.EMPTY);
                        if (!slot.mayPlace(stack)) {
                            continue;
                        }
                        slot.set(stack.copyWithCount(slot.getMaxStackSize(stack)));

                        String label = item + " from slot " + slotIndex + ", case " + free;
                        int before = count(helper, player, menu, item);
                        int stone = count(helper, player, menu, Items.STONE);
                        shiftClick(menu, player, slotIndex);
                        helper.assertValueEqual(count(helper, player, menu, item), before, label);
                        helper.assertValueEqual(count(helper, player, menu, Items.STONE), stone, "stone, " + label);
                    }
                }
            }
        });
    }

    private static void shiftClickCrafts(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            set(menu, GRID, Items.OAK_LOG, 3);
            expect(helper, menu, InventoryMenu.RESULT_SLOT, Items.OAK_PLANKS, 4);
            shiftClick(menu, player, InventoryMenu.RESULT_SLOT);
            helper.assertValueEqual(count(helper, player, menu, Items.OAK_PLANKS), 12, "planks");
            expect(helper, menu, INV_END - 1, Items.OAK_PLANKS, 12);
            expectEmpty(helper, menu, GRID);
            expectEmpty(helper, menu, InventoryMenu.RESULT_SLOT);
        });
    }

    private static void shiftClickCraftWithLittleRoom(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            fill(menu, INV, INV_END, Items.STONE);
            set(menu, GRID, Items.OAK_LOG, 3);
            shiftClick(menu, player, InventoryMenu.RESULT_SLOT);
            expect(helper, menu, GRID, Items.OAK_LOG, 3);

            // Room for 6: one full craft, then one that half fits and drops the other 2 planks.
            set(menu, INV, Items.OAK_PLANKS, 58);
            shiftClick(menu, player, InventoryMenu.RESULT_SLOT);
            expect(helper, menu, INV, Items.OAK_PLANKS, 64);
            expect(helper, menu, GRID, Items.OAK_LOG, 1);
            helper.assertValueEqual(dropped(helper, player, Items.OAK_PLANKS), 2, "dropped planks");
        });
    }

    private static void closingReturnsItems(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            for (int i = 0; i < 4; i++) {
                set(menu, GRID + i, Items.OAK_LOG, i + 1);
            }
            menu.setCarried(new ItemStack(Items.DIAMOND, 5));
            set(menu, CHEST, Items.DIRT, 7);
            player.closeContainer();
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu should be closed");
            helper.assertValueEqual(player.getInventory().countItem(Items.OAK_LOG), 10, "logs");
            helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 0, "planks");
            helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 5, "diamonds");
            helper.assertTrue(menu.getInputGridSlots().stream().noneMatch(Slot::hasItem), "grid should be empty");

            menu.mount.openCustomInventoryScreen(player);
            expect(helper, (DonkeyMenu) player.containerMenu, CHEST, Items.DIRT, 7);
        });
    }

    private static void closingWhenFull(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            fill(menu, INV, INV_END, Items.STONE);
            set(menu, GRID, Items.OAK_LOG, 10);
            player.closeContainer();
            helper.assertValueEqual(dropped(helper, player, Items.OAK_LOG), 10, "dropped logs");
            helper.assertValueEqual(player.getInventory().countItem(Items.STONE), 36 * 64, "stone");
        });
    }

    private static void losingChest(GameTestHelper helper) {
        withDonkey(helper, true, (player, menu) -> {
            helper.assertTrue(menu.stillValid(player), "menu should be valid while the donkey is next to the player");
            menu.mount.getSlot(499).set(ItemStack.EMPTY);
            helper.assertFalse(menu.stillValid(player), "menu should be invalid once the chest is gone");
        });
    }

    private interface DonkeyTest {
        void run(ServerPlayer player, DonkeyMenu menu);
    }

    private static void withDonkey(GameTestHelper helper, boolean chest, DonkeyTest test) {
        withPlayer(helper, player -> {
            openInventory(helper, player, EntityTypes.DONKEY, chest);
            test.run(player, (DonkeyMenu) player.containerMenu);
        });
    }

    static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            NetworkRegistry.configureMockConnection(player.connection.getConnection());
            // Creative players silently void items that do not fit.
            player.getAbilities().instabuild = false;
            player.snapTo(helper.absoluteVec(Vec3.ZERO));
            test.accept(player);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static void openInventory(GameTestHelper helper, ServerPlayer player, EntityType<? extends AbstractHorse> type, boolean chest) {
        spawnMount(helper, type, chest).openCustomInventoryScreen(player);
    }

    private static AbstractHorse spawnMount(GameTestHelper helper, EntityType<? extends AbstractHorse> type, boolean chest) {
        AbstractHorse mount = helper.spawn(type, Vec3.ZERO);
        mount.setNoAi(true);
        mount.setTamed(true);
        if (chest) {
            mount.getSlot(499).set(new ItemStack(Items.CHEST));
            helper.assertTrue(((AbstractChestedHorse) mount).hasChest(), "mount should have a chest");
        }
        return mount;
    }

    private static void shiftClick(DonkeyMenu menu, ServerPlayer player, int slot) {
        menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
    }

    private static void set(DonkeyMenu menu, int slot, Item item, int count) {
        menu.getSlot(slot).set(new ItemStack(item, count));
    }

    private static void fill(DonkeyMenu menu, int from, int to, Item item) {
        for (int slot = from; slot < to; slot++) {
            set(menu, slot, item, item.getDefaultMaxStackSize());
        }
    }

    private static int count(GameTestHelper helper, ServerPlayer player, DonkeyMenu menu, Item item) {
        int inMenu = menu.slots.stream().skip(GRID).map(Slot::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        return inMenu + dropped(helper, player, item);
    }

    private static int dropped(GameTestHelper helper, ServerPlayer player, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void expect(GameTestHelper helper, DonkeyMenu menu, int slot, Item item, int count) {
        ItemStack stack = menu.getSlot(slot).getItem();
        helper.assertTrue(stack.is(item) && stack.getCount() == count, "slot " + slot + " should hold " + count + " " + item + " but holds " + stack);
    }

    private static void expectEmpty(GameTestHelper helper, DonkeyMenu menu, int slot) {
        helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "slot " + slot + " should be empty but holds " + menu.getSlot(slot).getItem());
    }
}
