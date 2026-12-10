package com.pixulse.machines.client.gui;

import com.pixulse.machines.machine.SolidFuelGeneratorContainer;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class SolidFuelGeneratorGui extends MateContainerGui {
    private final SolidFuelGeneratorContainer generator;

    public SolidFuelGeneratorGui(EntityPlayer player, SolidFuelGeneratorTile tile) {
        this(new SolidFuelGeneratorContainer(player, tile));
    }

    private SolidFuelGeneratorGui(SolidFuelGeneratorContainer generator) {
        super(generator, 176, 176);
        this.generator = generator;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.solid_fuel_generator");
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == 0 ? SlotStyle.ACCENT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float energyRatio = generator.energy() / (float) Math.max(1, generator.capacity());
        MateGuiRenderer.drawEnergyBar(mc, guiLeft + 151, guiTop + 22, 13, 35, energyRatio);
        MateGuiRenderer.drawFlame(mc, guiLeft + 14, guiTop + 22, 12, generator.isGenerating() ? 1 : 0);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        String status = generator.isGenerating() ? "generating" : (generator.hasFuel() ? "paused" : "idle");
        fontRenderer.drawString(I18n.getString("mate.gui." + status), 38, 42, MateGuiTheme.TEXT_PRIMARY);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(151, 22, 13, 35, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy", generator.energy(),
                    generator.capacity())), mouseX, mouseY);
        } else if (isMouseInLocalRect(12, 38, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.insert_solid_fuel")), mouseX, mouseY);
        }
    }
}
