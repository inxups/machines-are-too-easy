package com.pixulse.machines.mixin;

import com.pixulse.machines.recipe.AnvilPlateRecipes;
import net.minecraft.Damage;
import net.minecraft.Entity;
import net.minecraft.EntityDamageResult;
import net.minecraft.EntityFallingSand;
import net.minecraft.EntityItem;
import net.minecraft.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityFallingSand.class)
abstract class FallingAnvilMixin {
    @Redirect(method = "fall", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/Entity;attackEntityFrom(Lnet/minecraft/Damage;)Lnet/minecraft/EntityDamageResult;"))
    private EntityDamageResult pressDroppedIngot(Entity target, Damage damage) {
        if (damage.isAnvil() && target instanceof EntityItem item && !item.worldObj.isRemote && !item.isDead) {
            var stack = item.getEntityItem();
            var recipe = AnvilPlateRecipes.find(stack.getItem());
            if (recipe != null && stack.stackSize > 0) {
                item.setEntityItemStack(new ItemStack(recipe.plate(), stack.stackSize));
                return new EntityDamageResult(item).setEntityWasAffected();
            }
        }
        return target.attackEntityFrom(damage);
    }
}
