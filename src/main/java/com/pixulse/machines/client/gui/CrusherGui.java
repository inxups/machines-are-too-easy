package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.pixulse.machines.machine.crusher.CrusherContainer;
import com.pixulse.machines.machine.crusher.CrusherTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class CrusherGui extends CoreContainerGui {
    private static final int ENERGY_X = 151;
    private static final int ENERGY_Y = 22;
    private static final int ENERGY_WIDTH = 13;
    private static final int ENERGY_HEIGHT = 48;

    private final CrusherContainer crusher;

    public CrusherGui(EntityPlayer player, CrusherTile tile) {
        this(new CrusherContainer(player, tile));
    }

    private CrusherGui(CrusherContainer crusher) {
        super(crusher, 176, 176);
        this.crusher = crusher;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.crusher");
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == CrusherTile.SLOT_OUTPUT ? SlotStyle.OUTPUT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        GuiRenderer.drawProgressArrow(mc, guiLeft + 67, guiTop + 42, 22, 12,
                crusher.progress() / (float) CrusherTile.STEEL_DUST.durationTicks());
        GuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + ENERGY_Y, ENERGY_WIDTH, ENERGY_HEIGHT,
                crusher.energy() / (float) Math.max(1, crusher.capacity()));
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(ENERGY_X, ENERGY_Y, ENERGY_WIDTH, ENERGY_HEIGHT, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy", crusher.energy(), crusher.capacity())),
                    mouseX, mouseY);
        }
    }
}
