package com.example.mountmod.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.example.mountmod.BreathBall;
import com.example.mountmod.MountMod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Registered by {@link DonkeyMenuTests}. */
final class HappyGhastTests {
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "breaths_exclude_each_other", HappyGhastTests::breathsExclude,
            "fire_breath_burns", HappyGhastTests::fireBurns,
            "frost_breath_freezes", HappyGhastTests::frostFreezes,
            "breath_leaves_blocks_alone", HappyGhastTests::blocksStay,
            "breath_needs_rider_enchantment_and_cooldown", HappyGhastTests::breathConditions,
            "elytra_makes_a_winged_harness", HappyGhastTests::wingedHarness,
            "dyeing_keeps_harness_upgrades", HappyGhastTests::dyeing);
    private static final int TARGET_HEIGHT = 14;

    private static void breathsExclude(GameTestHelper helper) {
        helper.assertFalse(Enchantment.areCompatible(MountEnchantmentTests.enchantment(helper, "mountmod:fire_breath"),
                MountEnchantmentTests.enchantment(helper, "mountmod:frost_breath")), "the breaths should exclude each other");
        helper.succeed();
    }

    private static void fireBurns(GameTestHelper helper) {
        withRider(helper, "mountmod:fire_breath", (player, ghast) -> {
            Pig pig = spawnTarget(helper);
            BreathBall.shoot(player);
            fly(helper, balls(helper, ghast).getFirst());
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.isOnFire(), "the target should be hurt and burning");
            helper.assertTrue(unhurt(ghast) && unhurt(player), "ghast and rider should be unhurt");
        });
    }

    private static void frostFreezes(GameTestHelper helper) {
        withRider(helper, "mountmod:frost_breath", (player, ghast) -> {
            Pig pig = spawnTarget(helper);
            pig.igniteForSeconds(5);
            BreathBall.shoot(player);
            fly(helper, balls(helper, ghast).getFirst());
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.isFullyFrozen() && !pig.isOnFire(), "the target should be hurt and frozen");
            double speed = pig.getAttributeValue(Attributes.MOVEMENT_SPEED);
            pig.tick();
            helper.assertTrue(pig.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "the target should be slowed");
            helper.assertTrue(pig.hasEffect(MobEffects.FREEZING), "the target should have the freezing effect");
            tick(pig, 90);
            helper.assertTrue(pig.isFullyFrozen(), "the effect should keep the target frozen");
            tick(pig, 20);
            helper.assertFalse(pig.hasEffect(MobEffects.FREEZING) || pig.isFullyFrozen(), "the target should thaw afterwards");
            helper.assertTrue(pig.isAlive(), "one hit should not kill a pig");
        });
    }

    private static void blocksStay(GameTestHelper helper) {
        BlockPos tnt = new BlockPos(0, TARGET_HEIGHT, 0);
        withRider(helper, "mountmod:fire_breath", (player, ghast) -> {
            helper.setBlock(tnt, Blocks.TNT);
            BreathBall.shoot(player);
            fly(helper, balls(helper, ghast).getFirst());
            helper.assertBlockPresent(Blocks.TNT, tnt);
            helper.assertBlockPresent(Blocks.AIR, tnt.below());
            helper.setBlock(tnt, Blocks.AIR);
        });
    }

    private static void breathConditions(GameTestHelper helper) {
        withRider(helper, "mountmod:fire_breath", (player, ghast) -> {
            BreathBall.shoot(player);
            BreathBall.shoot(player);
            helper.assertValueEqual(balls(helper, ghast).size(), 1, "balls during the cooldown");
            for (int i = 0; i < BreathBall.COOLDOWN; i++) {
                player.getCooldowns().tick();
            }
            player.stopRiding();
            BreathBall.shoot(player);
            helper.assertValueEqual(balls(helper, ghast).size(), 1, "balls when not riding");

            ServerPlayer driver = helper.makeMockServerPlayerInLevel();
            driver.startRiding(ghast, true, true);
            player.startRiding(ghast, true, true);
            helper.assertTrue(ghast.getControllingPassenger() == driver, "the first player should steer");
            BreathBall.shoot(player);
            helper.assertValueEqual(balls(helper, ghast).size(), 1, "balls from a passenger who does not steer");
            helper.getLevel().getServer().getPlayerList().remove(driver);
            // The ghast holds still for a moment after someone leaves; getting on ends that.
            player.stopRiding();
            player.startRiding(ghast, true, true);
            BreathBall.shoot(player);
            helper.assertValueEqual(balls(helper, ghast).size(), 2, "balls after the cooldown");

            for (int i = 0; i < BreathBall.COOLDOWN; i++) {
                player.getCooldowns().tick();
            }
            MountEnchantmentTests.wear(ghast, new ItemStack(Items.HARNESS.pick(DyeColor.RED)));
            BreathBall.shoot(player);
            helper.assertValueEqual(balls(helper, ghast).size(), 2, "balls from a plain harness");
            balls(helper, ghast).forEach(BreathBall::discard);
        });
    }

    private static void wingedHarness(GameTestHelper helper) {
        for (Item item : Items.HARNESS.asList()) {
            ItemStack harness = upgraded(helper, item);
            ItemStack winged = craft(helper, harness, new ItemStack(Items.ELYTRA));
            helper.assertTrue(winged.is(item) && winged.has(MountMod.WINGED.get()), item + " should get wings");
            expectUpgrades(helper, winged);
            helper.assertTrue(craft(helper, winged, new ItemStack(Items.ELYTRA)).isEmpty(), "a second elytra should not be used up");
        }

        HappyGhast ghast = helper.spawn(EntityTypes.HAPPY_GHAST, Vec3.ZERO);
        ItemStack plain = new ItemStack(Items.HARNESS.pick(DyeColor.RED));
        MountEnchantmentTests.wear(ghast, plain);
        double speed = ghast.getAttributeValue(Attributes.FLYING_SPEED);
        MountEnchantmentTests.wear(ghast, craft(helper, plain, new ItemStack(Items.ELYTRA)));
        helper.assertTrue(Math.abs(ghast.getAttributeValue(Attributes.FLYING_SPEED) - speed * 1.4) < 1e-4, "wings should add 40% flying speed");
        helper.succeed();
    }

    private static void dyeing(GameTestHelper helper) {
        for (DyeColor from : DyeColor.values()) {
            for (DyeColor to : DyeColor.values()) {
                ItemStack winged = craft(helper, upgraded(helper, Items.HARNESS.pick(from)), new ItemStack(Items.ELYTRA));
                ItemStack dyed = craft(helper, winged, new ItemStack(Items.DYE.pick(to)));
                if (from == to) {
                    helper.assertTrue(dyed.isEmpty(), "dyeing " + from + " again should do nothing");
                    continue;
                }
                helper.assertTrue(dyed.is(Items.HARNESS.pick(to)) && dyed.has(MountMod.WINGED.get()), from + " to " + to + " should keep the wings");
                expectUpgrades(helper, dyed);
            }
        }
        helper.succeed();
    }

    private static ItemStack upgraded(GameTestHelper helper, Item harness) {
        ItemStack stack = MountEnchantmentTests.enchanted(helper, harness, "mountmod:fire_breath", 1);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Puff"));
        return stack;
    }

    private static void expectUpgrades(GameTestHelper helper, ItemStack stack) {
        helper.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(MountEnchantmentTests.enchantment(helper, "mountmod:fire_breath"), stack), 1, "breath on " + stack);
        helper.assertValueEqual(stack.getHoverName().getString(), "Puff", "name");
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
        CraftingInput input = CraftingInput.of(items.length, 1, List.of(items));
        return helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private interface RiderTest {
        void run(ServerPlayer player, HappyGhast ghast);
    }

    /** The rider looks straight up, so nothing leaves the test's own column. */
    private static void withRider(GameTestHelper helper, String breath, RiderTest test) {
        DonkeyMenuTests.withPlayer(helper, player -> {
            HappyGhast ghast = helper.spawn(EntityTypes.HAPPY_GHAST, Vec3.ZERO);
            ghast.setNoAi(true);
            MountEnchantmentTests.wear(ghast, MountEnchantmentTests.enchanted(helper, Items.HARNESS.pick(DyeColor.RED), breath, 1));
            helper.assertTrue(player.startRiding(ghast, true, true), "player should be riding");
            player.setXRot(-90);
            player.xRotO = -90;
            test.run(player, ghast);
            ghast.discard();
        });
    }

    private static void tick(LivingEntity entity, int ticks) {
        for (int i = 0; i < ticks; i++) {
            entity.tickCount++;
            entity.tick();
        }
    }

    private static Pig spawnTarget(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityTypes.PIG, new Vec3(0, TARGET_HEIGHT, 0));
        pig.setNoAi(true);
        return pig;
    }

    private static List<BreathBall> balls(GameTestHelper helper, HappyGhast ghast) {
        return helper.getLevel().getEntities(MountMod.BREATH_BALL.get(), ghast.getBoundingBox().inflate(1, 30, 1), ball -> true);
    }

    private static void fly(GameTestHelper helper, BreathBall ball) {
        for (int i = 0; i < 40 && !ball.isRemoved(); i++) {
            ball.tick();
        }
        helper.assertTrue(ball.isRemoved(), "the ball should have hit something");
    }

    private static boolean unhurt(LivingEntity entity) {
        return entity.getHealth() == entity.getMaxHealth() && !entity.isOnFire();
    }
}
