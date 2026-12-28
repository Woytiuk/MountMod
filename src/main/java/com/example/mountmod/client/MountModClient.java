package com.example.mountmod.client;

import com.example.mountmod.BreathBall;
import com.example.mountmod.BreathPayload;
import com.example.mountmod.DonkeyMenu;
import com.example.mountmod.MountMod;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = MountMod.MODID, value = Dist.CLIENT)
final class MountModClient {
    static final KeyMapping BREATH_KEY = new KeyMapping("key.mountmod.breath", InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY);

    @SubscribeEvent
    static void registerScreens(RegisterEvent event) {
        // The screen's id must be the menu type's id.
        event.register(ClientRegistries.MENU_SCREEN, MountMod.DONKEY_MENU.getId(),
                () -> (MenuScreens.ScreenConstructor<DonkeyMenu, DonkeyScreen>) DonkeyScreen::new);
        event.register(ClientRegistries.ENTITY_RENDERER, MountMod.BREATH_BALL.getId(),
                () -> (EntityRendererProvider<BreathBall>) context -> new ThrownItemRenderer<>(context, 2, true));
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(BREATH_KEY);
    }

    @SubscribeEvent
    static void sendBreath(ClientTickEvent.Post event) {
        while (BREATH_KEY.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player != null && player.getVehicle() instanceof HappyGhast) {
                ClientPacketDistributor.sendToServer(new BreathPayload());
            }
        }
    }

    @SubscribeEvent
    static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GhastWingsLayer.LOCATION, GhastWingsLayer::createLayer);
    }

    @SubscribeEvent
    static void addLayers(EntityRenderersEvent.AddLayers event) {
        HappyGhastRenderer renderer = event.getRenderer(EntityTypes.HAPPY_GHAST);
        renderer.addLayer(new GhastWingsLayer(renderer, event.getContext().getEquipmentRenderer(), event.getEntityModels().bakeLayer(GhastWingsLayer.LOCATION)));
    }
}
