package com.pixulse.machines.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pixulse.machines.client.MateDisplay;
import net.minecraft.EntityRenderer;
import net.minecraft.GuiAchievement;
import net.minecraft.GuiEnchantment;
import net.minecraft.GuiMainMenu;
import net.minecraft.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Minecraft.class, EntityRenderer.class, GuiAchievement.class, GuiEnchantment.class, GuiMainMenu.class})
abstract class ViewportMixin {
    @WrapOperation(method = {"startGame", "loadScreen", "updateCameraAndRender", "renderWorld",
            "updateAchievementWindowScale", "drawGuiContainerBackgroundLayer", "renderSkybox"},
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glViewport(IIII)V"), remap = false)
    private void mate$drawableViewport(int x, int y, int width, int height, Operation<Void> original) {
        // The panorama is copied into a fixed 256x256 texture before restoring the window viewport.
        if ((Object) this instanceof GuiMainMenu && width == 256 && height == 256) {
            original.call(x, y, width, height);
            return;
        }
        MateDisplay.refresh();
        original.call(MateDisplay.pixels(x), MateDisplay.pixels(y),
                MateDisplay.pixels(width), MateDisplay.pixels(height));
    }
}
