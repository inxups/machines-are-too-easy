package com.pixulse.machines.mixin.client;

import com.pixulse.machines.client.emi.FluidEmiStack;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.emi.emi.search.EmiSearch", remap = false)
abstract class EmiFluidSearchMixin {
    @Redirect(method = "bake()V", at = @At(value = "INVOKE",
            target = "Ldev/emi/emi/api/stack/EmiStack;getItemStack()Lnet/minecraft/ItemStack;"), require = 0)
    private static ItemStack mate$findFluidMod(EmiStack stack) {
        ItemStack item = stack.getItemStack();
        if (item == null && stack instanceof FluidEmiStack) {
            // EMI 1.1.26 uses this item only to determine the fluid's mod in its search index.
            return new ItemStack(MATEBlocks.kineticMithrilFluidTank);
        }
        return item;
    }
}
