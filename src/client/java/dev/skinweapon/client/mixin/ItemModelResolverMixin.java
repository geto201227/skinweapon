package dev.skinweapon.client.mixin;

import dev.skinweapon.SkinWeaponMod;
import dev.skinweapon.client.SkinStore;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Подменяет модель только при отрисовке: настоящий предмет не меняется. */
@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
    @ModifyVariable(method = "appendItemLayers", at = @At("HEAD"), argsOnly = true)
    private ItemStack skinweapon$apply(ItemStack stack) {
        if (SkinStore.find(stack) == null) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, SkinWeaponMod.id("skinned"));
        return copy;
    }
}
