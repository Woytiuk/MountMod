package com.example.mountmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** Vanilla dyes a harness by making a new one, which would destroy its wings and enchantments. */
@Mixin(ShapelessRecipe.class)
abstract class ShapelessRecipeMixin {
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private void mountmod$keepHarnessUpgrades(CraftingInput input, CallbackInfoReturnable<ItemStack> callback) {
        ItemStack result = callback.getReturnValue();
        if (result.is(ItemTags.HARNESSES)) {
            input.items().stream().filter(stack -> stack.is(ItemTags.HARNESSES)).findFirst()
                    .ifPresent(harness -> result.applyComponents(harness.getComponentsPatch()));
        }
    }
}
