package com.example.mountmod.client;

import com.example.mountmod.DonkeyMenu;
import com.example.mountmod.MountMod;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = MountMod.MODID, value = Dist.CLIENT)
final class MountModClient {
    @SubscribeEvent
    static void registerScreens(RegisterEvent event) {
        // The screen's id must be the menu type's id.
        event.register(ClientRegistries.MENU_SCREEN, MountMod.DONKEY_MENU.getId(),
                () -> (MenuScreens.ScreenConstructor<DonkeyMenu, DonkeyScreen>) DonkeyScreen::new);
    }
}
