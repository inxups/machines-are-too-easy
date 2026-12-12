package com.pixulse.machines.mixin.client;

import com.pixulse.machines.client.blueprint.MultiblockBlueprintHud;
import net.minecraft.GuiIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiIngame.class)
abstract class BlueprintHudMixin {
    @Inject(method = "renderGameOverlay", at = @At("TAIL"))
    private void mate$renderBlueprintHud(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
        MultiblockBlueprintHud.render(partialTicks);
    }
}
