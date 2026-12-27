package com.example.mountmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.mountmod.DonkeyMenu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Mule;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    // Llamas are also AbstractChestedHorse, so match the two animals by name.
    @Inject(method = "openHorseInventory", at = @At("HEAD"), cancellable = true)
    private void mountmod$openDonkeyMenu(AbstractHorse horse, Container container, CallbackInfo ci) {
        if (horse instanceof Donkey || horse instanceof Mule) {
            DonkeyMenu.open((ServerPlayer) (Object) this, horse, container);
            ci.cancel();
        }
    }
}
