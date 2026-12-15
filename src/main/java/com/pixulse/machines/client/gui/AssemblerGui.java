package com.pixulse.machines.client.gui;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.assembler.AssemblerContainer;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.assembler.InductionHeat;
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
    protected boolean showSlotBackground(Slot slot) {
        return !assembler.recoverySlot(slot.slotNumber) || slot.getHasStack();
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (assembler.recoverySlot(slot.slotNumber)) return SlotStyle.OUTPUT;
        if (assembler.induction()) return slot.slotNumber == 3 ? SlotStyle.OUTPUT : SlotStyle.NORMAL;
        if (slot.slotNumber >= AssemblerTile.SLOT_OUTPUT && slot.slotNumber < assembler.machineSlots()) {
            return SlotStyle.OUTPUT;
        }
        if (slot.slotNumber == AssemblerTile.SLOT_FLUID_IN) {
            return SlotStyle.ACCENT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        if (assembler.induction()) {
            MateGuiRenderer.drawProgressBar(mc, guiLeft + 8, guiTop + 68, 140, 5,
                    assembler.heat() / 100F, MateGuiTheme.FLAME_FILL);
        } else {
            MATEFluid fluid = assembler.fluid();
            float ratio = assembler.fluidAmount() / (float) assembler.fluidCapacity();
            MateGuiRenderer.drawFluidBar(mc, guiLeft + 28, guiTop + 20, 13, 52, ratio, fluid);
        }

        float progressRatio = assembler.progressTotal() > 0
                ? assembler.progress() / (float) assembler.progressTotal()
                : 0.0F;
        MateGuiRenderer.drawProgressArrow(mc, guiLeft + 105.0F, guiTop + 40.0F, 22.0F, 12.0F, progressRatio);

        float energyRatio = assembler.energy() / (float) Math.max(1, assembler.energyCapacity());
        MateGuiRenderer.drawEnergyBar(mc, guiLeft + 155.0F, guiTop + 20.0F, 13.0F, 52.0F, energyRatio);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        if (!assembler.induction()) return;
        int heat = assembler.heat();
        String status = heat < assembler.minimumHeat()
                ? I18n.getStringParams("mate.gui.preheat", assembler.minimumHeat())
                : I18n.getStringParams("mate.gui.speed", InductionHeat.speedPercent(heat));
        guiFont.drawString(I18n.getStringParams("mate.gui.heat", heat) + "   " + status,
                8, 57, MateGuiTheme.TEXT_PRIMARY);
        guiFont.drawString(I18n.getStringParams("mate.gui.energy_rate", assembler.isRunning()
                ? assembler.activeEnergyPerTick() : 0), 8, 23, MateGuiTheme.TEXT_MUTED);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (!assembler.induction() && isMouseInLocalRect(28, 20, 13, 52, mouseX, mouseY)) {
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
            if (assembler.blocked()) {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.blocked_output")), mouseX, mouseY);
            } else if (assembler.isInsufficientEnergy()) {
                drawHoverTooltip(List.of(
                        I18n.getString("mate.gui.insufficient_energy"),
                        I18n.getStringParams("mate.gui.energy_rate", assembler.activeEnergyPerTick())
                ), mouseX, mouseY);
            } else if (assembler.induction() && assembler.heat() < assembler.minimumHeat()) {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.preheat", assembler.minimumHeat())), mouseX, mouseY);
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
        if (assembler.induction()) return;
        if (isMouseInLocalRect(8, 20, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.insert_fluid_bucket")), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(8, 56, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.fluid_container_output")), mouseX, mouseY);
        }
    }
}
