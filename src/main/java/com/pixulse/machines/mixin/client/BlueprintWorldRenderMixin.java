package com.pixulse.machines.mixin.client;

import com.pixulse.machines.client.blueprint.MultiblockBlueprintRenderer;
import net.minecraft.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class BlueprintWorldRenderMixin {
    @Inject(
            method = "renderWorld",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/EntityRenderer;renderRainSnow(F)V")
    )
    private void mate$renderBlueprintWorld(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        MultiblockBlueprintRenderer.render(partialTicks);
    }
}
