package com.pixulse.machines.client.gui;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.RefineryContainer;
import com.pixulse.machines.machine.RefineryTile;
import com.pixulse.machines.recipe.RefineryRecipe;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class RefineryGui extends MateContainerGui {
    private static final RefineryRecipe RECIPE = RefineryRecipe.OIL_TO_RAW_PLASTIC;
    private static final int TANK_X = 36;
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

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == RefineryTile.OUTPUT_SLOT ? SlotStyle.OUTPUT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        MATEFluid fluid = refinery.fluid();
        MateGuiRenderer.drawFluidBar(mc, guiLeft + TANK_X, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT,
                refinery.fluidAmount() / (float) Math.max(1, refinery.fluidCapacity()),
                fluid == null ? 0 : fluid.colorArgb(), fluid == null ? 0 : fluid.highlightArgb());
        MateGuiRenderer.drawProgressArrow(mc, guiLeft + 67, guiTop + 42, 22, 12,
                refinery.progress() / (float) RECIPE.durationTicks());
        MateGuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT,
                refinery.energy() / (float) Math.max(1, refinery.capacity()));
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            MATEFluid fluid = refinery.fluid();
            String amount = fluid == null
                    ? I18n.getStringParams("mate.gui.fluid_empty", refinery.fluidCapacity())
                    : I18n.getStringParams("mate.gui.fluid", I18n.getString(fluid.translationKey()),
                            refinery.fluidAmount(), refinery.fluidCapacity());
            drawHoverTooltip(List.of(amount), mouseX, mouseY);
        } else if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy", refinery.energy(), refinery.capacity())),
                    mouseX, mouseY);
        } else if (isMouseInLocalRect(67, 42, 22, 12, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy_rate", RECIPE.energyPerTick())),
                    mouseX, mouseY);
        }
    }
}
