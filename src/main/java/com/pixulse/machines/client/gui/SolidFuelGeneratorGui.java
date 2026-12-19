package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorContainer;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class SolidFuelGeneratorGui extends CoreContainerGui {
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
        return I18n.getString(generator.usesOil() ? "container.oil_generator" : "container.solid_fuel_generator");
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return !generator.usesOil() && slot.slotNumber == 0 ? SlotStyle.ACCENT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float energyRatio = generator.energy() / (float) Math.max(1, generator.capacity());
        GuiRenderer.drawEnergyBar(mc, guiLeft + 151, guiTop + 22, 13, 35, energyRatio);
        if (generator.usesOil()) {
            var oil = generator.oilType();
            GuiRenderer.drawFluidBar(mc, guiLeft + 12, guiTop + 22, 13, 35,
                    generator.oilAmount() / (float) FluidTankTile.CAPACITY, oil, FluidSprites::drawTiled);
        } else {
            GuiRenderer.drawFlame(mc, guiLeft + 14, guiTop + 22, 12, generator.isGenerating() ? 1 : 0);
        }
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        if (generator.usesOil()) {
            String amount = generator.wrongFluid() ? I18n.getString("mate.generator.wrong_fluid")
                    : generator.oilAmount() + " / " + FluidTankTile.CAPACITY + " mB";
            guiFont.drawString(amount, 33, 25, GuiTheme.TEXT_PRIMARY);
            int rate = generator.isGenerating() ? RefinedOilGeneratorTile.RATE : 0;
            guiFont.drawString(rate + " RE/t", 33, 44, GuiTheme.TEXT_BRIGHT);
            guiFont.drawString(I18n.getString(generator.oilType() == MATEFluid.ETHANOL ? "mate.generator.ethanol_rate" : "mate.generator.oil_rate"), 10, 64, GuiTheme.TEXT_MUTED);
            return;
        }
        String status = generator.isGenerating() ? "generating" : (generator.hasFuel() ? "paused" : "idle");
        guiFont.drawString(I18n.getString("mate.gui." + status), 38, 42, GuiTheme.TEXT_PRIMARY);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(151, 22, 13, 35, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy", generator.energy(),
                    generator.capacity())), mouseX, mouseY);
        } else if (generator.usesOil()) {
            if (isMouseInLocalRect(12, 22, 13, 35, mouseX, mouseY)) {
                drawHoverTooltip(List.of(I18n.getString(generator.oilType().translationKey())), mouseX, mouseY);
            }
        } else if (isMouseInLocalRect(12, 38, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.insert_solid_fuel")), mouseX, mouseY);
        }
    }
}
