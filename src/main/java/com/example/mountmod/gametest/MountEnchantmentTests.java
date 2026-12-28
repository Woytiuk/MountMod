package com.example.mountmod.gametest;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.nautilus.Nautilus;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/** Registered by {@link DonkeyMenuTests}. */
final class MountEnchantmentTests {
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "enchanting_table_offers", MountEnchantmentTests::enchantingTableOffers,
            "speed_and_jump_scale_with_level", MountEnchantmentTests::speedAndJump,
            "jump_does_not_hurt_the_horse", MountEnchantmentTests::jumpIsSafe,
            "protection_reduces_damage", MountEnchantmentTests::protection,
            "night_vision_goes_to_the_rider", MountEnchantmentTests::nightVision);

    private static void enchantingTableOffers(GameTestHelper helper) {
        Set<String> protection = Set.of("minecraft:protection", "minecraft:fire_protection", "minecraft:blast_protection", "minecraft:projectile_protection");
        for (Item item : new Item[] {Items.LEATHER_HORSE_ARMOR, Items.COPPER_HORSE_ARMOR, Items.IRON_HORSE_ARMOR, Items.GOLDEN_HORSE_ARMOR, Items.DIAMOND_HORSE_ARMOR, Items.NETHERITE_HORSE_ARMOR}) {
            expectOffers(helper, item, protection, "mountmod:speed", "mountmod:jump");
        }
        for (Item item : new Item[] {Items.COPPER_NAUTILUS_ARMOR, Items.IRON_NAUTILUS_ARMOR, Items.GOLDEN_NAUTILUS_ARMOR, Items.DIAMOND_NAUTILUS_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR}) {
            expectOffers(helper, item, protection, "mountmod:speed", "mountmod:night_vision");
        }
        Items.HARNESS.forEach(item -> expectOffers(helper, item, Set.of(), "mountmod:fire_breath", "mountmod:frost_breath"));
        helper.assertTrue(offers(helper, Items.DIAMOND_CHESTPLATE).stream().noneMatch(id -> id.startsWith("mountmod:")), "player armor should not get mount enchantments");
        helper.succeed();
    }

    private static void expectOffers(GameTestHelper helper, Item item, Set<String> shared, String... own) {
        helper.assertTrue(new ItemStack(item).isEnchantable(), item + " should be enchantable");
        helper.assertValueEqual(offers(helper, item), Stream.concat(shared.stream(), Stream.of(own)).collect(Collectors.toSet()), "offers for " + item);
    }

    private static Set<String> offers(GameTestHelper helper, Item item) {
        var table = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE);
        return Stream.iterate(1, cost -> cost <= 50, cost -> cost + 1)
                .flatMap(cost -> EnchantmentHelper.getAvailableEnchantmentResults(cost, new ItemStack(item), table.stream()).stream())
                .map(result -> result.enchantment().getRegisteredName()).collect(Collectors.toSet());
    }

    private static void speedAndJump(GameTestHelper helper) {
        Horse horse = helper.spawn(EntityTypes.HORSE, Vec3.ZERO);
        Nautilus nautilus = helper.spawn(EntityTypes.NAUTILUS, Vec3.ZERO);
        double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double jump = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
        double swim = nautilus.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int level = 1; level <= 4; level++) {
            ItemStack armor = enchanted(helper, Items.IRON_HORSE_ARMOR, "mountmod:speed", level);
            armor.enchant(enchantment(helper, "mountmod:jump"), level);
            wear(horse, armor);
            wear(nautilus, enchanted(helper, Items.IRON_NAUTILUS_ARMOR, "mountmod:speed", level));
            expectClose(helper, horse.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * (1 + 0.1 * level), "horse speed " + level);
            expectClose(helper, horse.getAttributeValue(Attributes.JUMP_STRENGTH), jump * (1 + 0.1 * level), "horse jump " + level);
            expectClose(helper, nautilus.getAttributeValue(Attributes.MOVEMENT_SPEED), swim * (1 + 0.1 * level), "nautilus speed " + level);
        }
        wear(horse, ItemStack.EMPTY);
        expectClose(helper, horse.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed without armor");
        expectClose(helper, horse.getAttributeValue(Attributes.JUMP_STRENGTH), jump, "jump without armor");
        helper.succeed();
    }

    /** The strongest horse with the highest level lands on flat ground after a full jump. */
    private static void jumpIsSafe(GameTestHelper helper) {
        Horse horse = helper.spawn(EntityTypes.HORSE, Vec3.ZERO);
        horse.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(1.0);
        wear(horse, enchanted(helper, Items.IRON_HORSE_ARMOR, "mountmod:jump", 4));
        double height = 0;
        for (double velocity = horse.getAttributeValue(Attributes.JUMP_STRENGTH); velocity > 0; velocity = (velocity - 0.08) * 0.98) {
            height += velocity;
        }
        helper.assertTrue(height > 8, "Jump IV should clear 8 blocks, was " + height);
        helper.assertFalse(horse.causeFallDamage(height, 1, helper.getLevel().damageSources().fall()), "a jump of " + height + " blocks should not hurt");
        helper.succeed();
    }

    private static void protection(GameTestHelper helper) {
        Horse horse = helper.spawn(EntityTypes.HORSE, Vec3.ZERO);
        for (int level = 1; level <= 4; level++) {
            wear(horse, enchanted(helper, Items.IRON_HORSE_ARMOR, "minecraft:protection", level));
            float protection = EnchantmentHelper.getDamageProtection(helper.getLevel(), horse, helper.getLevel().damageSources().generic());
            helper.assertValueEqual(protection, (float) level, "protection " + level);
        }
        helper.succeed();
    }

    private static void nightVision(GameTestHelper helper) {
        DonkeyMenuTests.withPlayer(helper, player -> {
            Nautilus nautilus = helper.spawn(EntityTypes.NAUTILUS, Vec3.ZERO);
            wear(nautilus, enchanted(helper, Items.IRON_NAUTILUS_ARMOR, "mountmod:night_vision", 1));
            nautilus.tickCount = 20;
            EnchantmentHelper.tickEffects(helper.getLevel(), nautilus);
            helper.assertFalse(player.hasEffect(MobEffects.NIGHT_VISION), "a player who is not riding should get nothing");

            helper.assertTrue(player.startRiding(nautilus, true, true), "player should be riding");
            EnchantmentHelper.tickEffects(helper.getLevel(), nautilus);
            helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "the rider should get night vision");
            // Below 200 ticks the client flickers; the next refresh comes after 20.
            helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION).getDuration() - 20 > 200, "night vision should not flicker");
            helper.assertFalse(nautilus.hasEffect(MobEffects.NIGHT_VISION), "the nautilus itself should get nothing");
        });
    }

    static Holder<Enchantment> enchantment(GameTestHelper helper, String id) {
        return helper.getLevel().registryAccess().getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(id)));
    }

    static ItemStack enchanted(GameTestHelper helper, Item item, String id, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(enchantment(helper, id), level);
        return stack;
    }

    /** Attribute changes from equipment are applied on the next tick. */
    static void wear(LivingEntity mount, ItemStack armor) {
        mount.setItemSlot(EquipmentSlot.BODY, armor);
        mount.tick();
    }

    private static void expectClose(GameTestHelper helper, double actual, double expected, String label) {
        helper.assertTrue(Math.abs(actual - expected) < 1e-4, label + ": expected " + expected + " but was " + actual);
    }
}
