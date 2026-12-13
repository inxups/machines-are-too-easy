package com.pixulse.machines.client.gui;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.assembler.AssemblerContainer;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class AssemblerGui extends MateContainerGui {
    private final AssemblerContainer assembler;

    public AssemblerGui(EntityPlayer player, AssemblerTile tile) {
        this(new AssemblerContainer(player, tile));
    }

    private AssemblerGui(AssemblerContainer assembler) {
        super(assembler, 176, 176);
        this.assembler = assembler;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString(assembler.titleKey());
    }

    public MATEFluid hoveredTankFluid(int mouseX, int mouseY) {
        return isMouseInLocalRect(28, 20, 13, 52, mouseX, mouseY) && assembler.fluidAmount() > 0
                ? assembler.fluid()
                : null;
    }

    public int hoveredTankFluidAmount(int mouseX, int mouseY) {
        return hoveredTankFluid(mouseX, mouseY) != null ? assembler.fluidAmount() : 0;
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (slot.slotNumber == AssemblerTile.SLOT_OUTPUT) {
            return SlotStyle.OUTPUT;
        }
        if (slot.slotNumber == AssemblerTile.SLOT_FLUID_IN) {
            return SlotStyle.ACCENT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        MATEFluid fluid = assembler.fluid();
        float fluidRatio = fluid == null ? 0.0F
                : assembler.fluidAmount() / (float) Math.max(1, assembler.fluidCapacity());
        int fillArgb = fluid == null ? 0 : fluid.colorArgb();
        int highlightArgb = fluid == null ? 0 : fluid.highlightArgb();
        MateGuiRenderer.drawFluidBar(mc, guiLeft + 28.0F, guiTop + 20.0F, 13.0F, 52.0F,
                fluidRatio, fillArgb, highlightArgb);

        float progressRatio = assembler.progressTotal() > 0
                ? assembler.progress() / (float) assembler.progressTotal()
                : 0.0F;
        MateGuiRenderer.drawProgressArrow(mc, guiLeft + 105.0F, guiTop + 40.0F, 22.0F, 12.0F, progressRatio);

        float energyRatio = assembler.energy() / (float) Math.max(1, assembler.energyCapacity());
        MateGuiRenderer.drawEnergyBar(mc, guiLeft + 155.0F, guiTop + 20.0F, 13.0F, 52.0F, energyRatio);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(28, 20, 13, 52, mouseX, mouseY)) {
            MATEFluid fluid = assembler.fluid();
            if (fluid == null || assembler.fluidAmount() <= 0) {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.fluid_empty", assembler.fluidCapacity())),
                        mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.fluid",
                        I18n.getString(fluid.translationKey()),
                        assembler.fluidAmount(),
                        assembler.fluidCapacity())), mouseX, mouseY);
            }
            return;
        }
        if (isMouseInLocalRect(155, 20, 13, 52, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy",
                    assembler.energy(), assembler.energyCapacity())), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(105, 40, 22, 12, mouseX, mouseY)) {
            if (assembler.isInsufficientEnergy()) {
                drawHoverTooltip(List.of(
                        I18n.getString("mate.gui.insufficient_energy"),
                        I18n.getStringParams("mate.gui.energy_rate", assembler.activeEnergyPerTick())
                ), mouseX, mouseY);
            } else if (assembler.progress() > 0 && assembler.progressTotal() > 0) {
                int pct = Math.min(100, assembler.progress() * 100 / assembler.progressTotal());
                drawHoverTooltip(List.of(
                        I18n.getStringParams("mate.gui.progress", pct),
                        I18n.getStringParams("mate.gui.energy_rate", assembler.activeEnergyPerTick())
                ), mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
            return;
        }
        if (isMouseInLocalRect(8, 20, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.insert_fluid_bucket")), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(8, 56, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.fluid_container_output")), mouseX, mouseY);
        }
    }
}
