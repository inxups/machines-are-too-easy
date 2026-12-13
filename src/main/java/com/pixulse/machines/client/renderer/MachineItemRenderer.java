package com.pixulse.machines.client.renderer;

import moddedmite.rustedironcore.api.model.BuiltInEntityRenderer;
import moddedmite.rustedironcore.api.model.JsonModelDisplayContext;
import moddedmite.rustedironcore.api.model.JsonModelRenderContext;
import net.minecraft.EntityLivingBase;
import net.minecraft.ItemStack;
import net.minecraft.MathHelper;

@FunctionalInterface
public interface MachineItemRenderer extends BuiltInEntityRenderer {
    int FULL_LIGHT = 0xF000F0;

    void renderWithLight(int packedLight);

    @Override
    default void render(ItemStack stack, JsonModelDisplayContext context) {
        renderWithLight(FULL_LIGHT);
    }

    @Override
    default void render(EntityLivingBase holder, ItemStack stack, JsonModelDisplayContext context) {
        if (holder == null || holder.worldObj == null) {
            render(stack, context);
        } else if (context.isFirstPerson()) {
            // Match MITE's first-person lightmap sample at the player's position.
            renderWithLight(holder.worldObj.getLightBrightnessForSkyBlocks(
                    MathHelper.floor_double(holder.posX), MathHelper.floor_double(holder.posY),
                    MathHelper.floor_double(holder.posZ), 0));
        } else {
            renderWithLight(holder.isBurning() ? FULL_LIGHT
                    : holder.getBrightnessForRender(JsonModelRenderContext.partialTick()));
        }
    }
}
