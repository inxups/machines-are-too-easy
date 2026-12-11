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
            var recipe = stack != null ? AnvilPlateRecipes.find(stack.getItem()) : null;
            if (recipe != null && stack.stackSize > 0) {
                int produced = recipe.rollOutputCount(stack.stackSize, item.worldObj.rand);
                if (produced > 0) {
                    item.setEntityItemStack(new ItemStack(recipe.plate(), produced));
                    return new EntityDamageResult(item).setEntityWasAffected();
                }
                item.setDead();
                item.tryRemoveFromWorldUniques();
                return new EntityDamageResult(item).setEntityWasDestroyed();
            }
        }
        return target.attackEntityFrom(damage);
    }
}
