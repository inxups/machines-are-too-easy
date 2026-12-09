package com.pixulse.machines.client.gui;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import net.minecraft.EntityPlayer;
import net.minecraft.GuiContainer;
import net.minecraft.I18n;
import net.minecraft.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class BasicAlloyFurnaceGui extends GuiContainer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(MachinesAreTooEasy.MOD_ID, "textures/gui/basic_alloy_furnace.png");

    private final BasicAlloyFurnaceTile tile;

    public BasicAlloyFurnaceGui(EntityPlayer player, BasicAlloyFurnaceTile tile) {
        super(new BasicAlloyFurnaceContainer(player, tile));
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = tile.hasCustomName()
                ? tile.getCustomNameOrUnlocalized()
                : I18n.getString(tile.getCustomNameOrUnlocalized());
        fontRenderer.drawString(title, xSize / 2 - fontRenderer.getStringWidth(title) / 2, 6, 0x404040);
        fontRenderer.drawString(I18n.getString("container.inventory"), 8, ySize - 96 + 2, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

        if (tile.isBurning()) {
            int flame = tile.getBurnTimeRemainingScaled(12);
            drawTexturedModalRect(guiLeft + 56, guiTop + 36 + 12 - flame, 176, 12 - flame, 14, flame + 2);
        }

        int progress = tile.getCookProgressScaled(24);
        if (progress > 0) {
            drawTexturedModalRect(guiLeft + 86, guiTop + 34, 176, 14, progress, 16);
        }
    }
}
