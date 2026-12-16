package com.pixulse.machines.mixin.client;

import com.pixulse.machines.client.gui.ItemGuide;
import net.minecraft.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class GuideRenderMixin {
    // RIC onDraw runs inside GuiScreen.drawScreen, before container tooltips and EMI.
    @Inject(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/GuiScreen;drawScreen(IIF)V", shift = At.Shift.AFTER))
    private void mate$guide(float partialTicks, CallbackInfo ci) {
        ItemGuide.draw();
    }
}
