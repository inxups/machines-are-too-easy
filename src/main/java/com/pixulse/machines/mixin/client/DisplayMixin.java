package com.pixulse.machines.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pixulse.machines.client.MateDisplay;
import net.minecraft.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(Minecraft.class)
abstract class DisplayMixin {
    @Inject(method = "startGame", at = @At("HEAD"))
    private void mate$prepareWindow(CallbackInfo ci) {
        MateDisplay.beforeWindow();
    }

    @WrapOperation(method = {"screenshotListener", "takeScreenshot"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/ScreenShotHelper;saveScreenshot(Ljava/io/File;II)Ljava/lang/String;"))
    private String mate$captureDrawable(File directory, int width, int height, Operation<String> original) {
        return original.call(directory, MateDisplay.pixels(width), MateDisplay.pixels(height));
    }
}
