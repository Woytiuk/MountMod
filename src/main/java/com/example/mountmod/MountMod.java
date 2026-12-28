package com.example.mountmod;

import java.util.List;
import java.util.Map;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MountMod.MODID)
public class MountMod {
    public static final String MODID = "mountmod";

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<DonkeyMenu>> DONKEY_MENU =
            MENUS.register("donkey", () -> IMenuTypeExtension.create(DonkeyMenu::fromNetwork));

    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<BreathBall>> BREATH_BALL =
            ENTITY_TYPES.register("breath_ball", id -> EntityType.Builder.<BreathBall>of(BreathBall::new, MobCategory.MISC)
                    .noLootTable().sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    private static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    /** On a harness that was combined with an elytra. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> WINGED =
            DATA_COMPONENTS.registerComponentType("winged", builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    public MountMod(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(MountMod::makeMountArmorEnchantable);
        modEventBus.addListener(MountMod::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(BreathPayload.TYPE, BreathPayload.STREAM_CODEC, (payload, context) -> BreathBall.shoot(context.player()));
    }

    private static void makeMountArmorEnchantable(ModifyDefaultComponentsEvent event) {
        Map<ArmorMaterial, List<Item>> armor = Map.of(
                ArmorMaterials.LEATHER, List.of(Items.LEATHER_HORSE_ARMOR),
                ArmorMaterials.COPPER, List.of(Items.COPPER_HORSE_ARMOR, Items.COPPER_NAUTILUS_ARMOR),
                ArmorMaterials.IRON, List.of(Items.IRON_HORSE_ARMOR, Items.IRON_NAUTILUS_ARMOR),
                ArmorMaterials.GOLD, List.of(Items.GOLDEN_HORSE_ARMOR, Items.GOLDEN_NAUTILUS_ARMOR),
                ArmorMaterials.DIAMOND, List.of(Items.DIAMOND_HORSE_ARMOR, Items.DIAMOND_NAUTILUS_ARMOR),
                ArmorMaterials.NETHERITE, List.of(Items.NETHERITE_HORSE_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR));
        armor.forEach((material, items) -> items.forEach(item -> event.modify(item, (components, registries, i) ->
                components.set(DataComponents.ENCHANTABLE, new Enchantable(material.enchantmentValue())))));
        // Harnesses have no material; this is the value of leather.
        Items.HARNESS.forEach(item -> event.modify(item, (components, registries, i) -> components.set(DataComponents.ENCHANTABLE, new Enchantable(15))));
    }
}
