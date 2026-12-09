package com.pixulse.machines.client.gui;

import com.pixulse.machines.machine.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class BasicAlloyFurnaceGui extends MateContainerGui {
    private final BasicAlloyFurnaceTile tile;

    public BasicAlloyFurnaceGui(EntityPlayer player, BasicAlloyFurnaceTile tile) {
        super(new BasicAlloyFurnaceContainer(player, tile), 176, 176);
        this.tile = tile;
    }

    @Override
    protected String getGuiTitle() {
        return tile.hasCustomName()
                ? tile.getCustomNameOrUnlocalized()
                : I18n.getString(tile.getCustomNameOrUnlocalized());
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (slot.slotNumber == BasicAlloyFurnaceTile.SLOT_OUTPUT) {
            return SlotStyle.OUTPUT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float burnRatio = tile.isBurning()
                ? tile.burnTime / (float) Math.max(1, tile.currentItemBurnTime)
                : 0.0F;
        MateGuiRenderer.drawFlame(mc, guiLeft + 58.0F, guiTop + 41.0F, 12.0F, burnRatio);

        float cookRatio = tile.cookTimeTotal > 0 ? tile.cookTime / (float) tile.cookTimeTotal : 0.0F;
        MateGuiRenderer.drawProgressArrow(mc, guiLeft + 88.0F, guiTop + 39.0F, 22.0F, 12.0F, cookRatio);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(56, 40, 16, 14, mouseX, mouseY)) {
            if (tile.isBurning()) {
                drawHoverTooltip(List.of(
                        I18n.getStringParams("mate.gui.burn_remaining", tile.burnTime),
                        I18n.getStringParams("mate.gui.heat_level", tile.heatLevel)
                ), mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
            return;
        }

        if (isMouseInLocalRect(86, 37, 26, 16, mouseX, mouseY) && tile.cookTime > 0 && tile.cookTimeTotal > 0) {
            int pct = Math.min(100, tile.cookTime * 100 / tile.cookTimeTotal);
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.progress", pct)), mouseX, mouseY);
        }
    }
}
