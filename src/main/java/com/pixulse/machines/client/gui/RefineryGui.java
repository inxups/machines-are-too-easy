package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.refinery.RefineryContainer;
import com.pixulse.machines.machine.refinery.RefineryTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class RefineryGui extends CoreContainerGui {
    private static final int INPUT_TANK_X = 20;
    private static final int ARROW_X = 49;
    private static final int ARROW_Y = 40;
    private static final int OUTPUT_TANK_X = 117;
    private static final int ENERGY_X = 151;
    private static final int METER_Y = 22;
    private static final int METER_WIDTH = 13;
    private static final int METER_HEIGHT = 48;

    private final RefineryContainer refinery;

    public RefineryGui(EntityPlayer player, RefineryTile tile) {
        this(new RefineryContainer(player, tile));
    }

    private RefineryGui(RefineryContainer refinery) {
        super(refinery, 176, 176);
        this.refinery = refinery;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.refinery");
    }

    public MATEFluid hoveredTankFluid(int mouseX, int mouseY) {
        if (isMouseInLocalRect(INPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)
                && refinery.inputFluidAmount() > 0) {
            return refinery.inputFluid();
        }
        if (isMouseInLocalRect(OUTPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)
                && refinery.outputFluidAmount() > 0) {
            return refinery.outputFluid();
        }
        return null;
    }

    public int hoveredTankFluidAmount(int mouseX, int mouseY) {
        if (isMouseInLocalRect(INPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)
                && refinery.inputFluid() != null && refinery.inputFluidAmount() > 0) {
            return refinery.inputFluidAmount();
        }
        if (isMouseInLocalRect(OUTPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)
                && refinery.outputFluid() != null && refinery.outputFluidAmount() > 0) {
            return refinery.outputFluidAmount();
        }
        return 0;
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == RefineryTile.OUTPUT_SLOT ? SlotStyle.OUTPUT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        drawFluidMeter(INPUT_TANK_X, refinery.inputFluid(), refinery.inputFluidAmount(), refinery.inputFluidCapacity());
        drawFluidMeter(OUTPUT_TANK_X, refinery.outputFluid(), refinery.outputFluidAmount(), refinery.outputFluidCapacity());
        float progressRatio = refinery.progressTotal() > 0
                ? refinery.progress() / (float) refinery.progressTotal()
                : 0.0F;
        GuiRenderer.drawProgressArrow(mc, guiLeft + ARROW_X, guiTop + ARROW_Y, 22, 12, progressRatio);
        GuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT,
                refinery.energy() / (float) Math.max(1, refinery.capacity()));
    }

    private void drawFluidMeter(int x, MATEFluid fluid, int amount, int capacity) {
        float ratio = fluid == null || amount <= 0 ? 0.0F : amount / (float) Math.max(1, capacity);
        GuiRenderer.drawFluidBar(mc, guiLeft + x, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT, ratio,
                fluid, FluidSprites::drawTiled);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(INPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            drawTankTooltip("mate.gui.refinery.input_tank", refinery.inputFluid(),
                    refinery.inputFluidAmount(), refinery.inputFluidCapacity(), mouseX, mouseY);
        } else if (isMouseInLocalRect(OUTPUT_TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            drawTankTooltip("mate.gui.refinery.output_tank", refinery.outputFluid(),
                    refinery.outputFluidAmount(), refinery.outputFluidCapacity(), mouseX, mouseY);
        } else if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy", refinery.energy(), refinery.capacity())),
                    mouseX, mouseY);
        } else if (isMouseInLocalRect(ARROW_X, ARROW_Y, 22, 12, mouseX, mouseY)) {
            if (refinery.activeEnergyPerTick() > 0) {
                if (refinery.progress() > 0 && refinery.progressTotal() > 0) {
                    int pct = Math.min(100, refinery.progress() * 100 / refinery.progressTotal());
                    drawHoverTooltip(List.of(
                            I18n.getStringParams("mate.gui.progress", pct),
                            I18n.getStringParams("mate.gui.energy_rate", refinery.activeEnergyPerTick())
                    ), mouseX, mouseY);
                } else {
                    drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy_rate",
                            refinery.activeEnergyPerTick())), mouseX, mouseY);
                }
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
        }
    }

    private void drawTankTooltip(String labelKey, MATEFluid fluid, int amount, int capacity, int mouseX, int mouseY) {
        String amountText = fluid == null || amount <= 0
                ? I18n.getStringParams("mate.gui.fluid_empty", capacity)
                : I18n.getStringParams("mate.gui.fluid", I18n.getString(fluid.translationKey()), amount, capacity);
        drawHoverTooltip(List.of(I18n.getString(labelKey), amountText), mouseX, mouseY);
    }
}
