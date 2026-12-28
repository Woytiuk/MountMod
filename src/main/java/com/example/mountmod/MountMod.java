package com.example.mountmod;

import java.util.List;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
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
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MountMod.MODID)
public class MountMod {
    public static final String MODID = "mountmod";

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<DonkeyMenu>> DONKEY_MENU =
            MENUS.register("donkey", () -> IMenuTypeExtension.create(DonkeyMenu::fromNetwork));

    public MountMod(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        modEventBus.addListener(MountMod::makeMountArmorEnchantable);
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
    }
}
