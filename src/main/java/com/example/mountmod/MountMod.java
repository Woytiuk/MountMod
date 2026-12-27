package com.example.mountmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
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
    }
}
