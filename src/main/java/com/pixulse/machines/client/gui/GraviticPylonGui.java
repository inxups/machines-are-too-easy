package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonContainer;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class GraviticPylonGui extends CoreContainerGui {
    private static final int ENERGY_X = 152;
    private static final int METER_Y = 20;
    private static final int METER_W = 12;
    private static final int METER_H = 50;

    private final GraviticPylonContainer pylon;

    public GraviticPylonGui(EntityPlayer player, GraviticPylonTile tile) {
        this(new GraviticPylonContainer(player, tile));
    }

    private GraviticPylonGui(GraviticPylonContainer pylon) {
        super(pylon, 176, 176);
        this.pylon = pylon;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.gravitic_pylon");
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == 0 ? SlotStyle.ACCENT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float ratio = pylon.energy() / (float) Math.max(1, pylon.energyCapacity());
        GuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_W, METER_H, ratio);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        String statusKey = switch (pylon.linkStatus()) {
            case GraviticPylonTile.STATUS_LINKED_T2 -> "mate.pylon.status.t2";
            case GraviticPylonTile.STATUS_LINKED_T3 -> "mate.pylon.status.t3";
            case GraviticPylonTile.STATUS_CARD_OFFLINE -> "mate.pylon.status.offline";
            case GraviticPylonTile.STATUS_QUOTA_FULL -> "mate.pylon.status.full";
            default -> "mate.pylon.status.native";
        };
        int tierColor = GraviticTier.glowColorArgb(pylon.effectiveTier());
        guiFont.drawString(I18n.getString(statusKey), 8, 48, tierColor);

        int upkeep = GraviticTier.upkeepPerPylon(pylon.effectiveTier());
        String upkeepLine = I18n.getStringParams("mate.pylon.upkeep", upkeep);
        if (pylon.isStarved()) {
            upkeepLine += " (" + I18n.getString("mate.pylon.starved") + ")";
        }
        guiFont.drawString(upkeepLine, 8, 60, pylon.isStarved() ? 0xFFF87171 : GuiTheme.TEXT_MUTED);

        if (pylon.linkStatus() == GraviticPylonTile.STATUS_LINKED_T2
                || pylon.linkStatus() == GraviticPylonTile.STATUS_LINKED_T3
                || pylon.linkStatus() == GraviticPylonTile.STATUS_QUOTA_FULL) {
            guiFont.drawString(I18n.getStringParams("mate.pylon.bound_info",
                    pylon.txX(), pylon.txY(), pylon.txZ(), pylon.txBoundCount()), 8, 72, GuiTheme.TEXT_MUTED);
        } else {
            guiFont.drawString(I18n.getString(pylon.hasTarget()
                    ? "mate.pylon.main_linked" : "mate.pylon.main_unlinked"), 8, 72, GuiTheme.TEXT_MUTED);
        }
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_W, METER_H, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy",
                    pylon.energy(), pylon.energyCapacity())), mouseX, mouseY);
        } else if (isMouseInLocalRect(80, 26, 16, 16, mouseX, mouseY) && !getSlot(0).getHasStack()) {
            drawHoverTooltip(List.of(I18n.getString("mate.pylon.insert_card")), mouseX, mouseY);
        }
    }

    private Slot getSlot(int index) {
        return inventorySlots.getSlot(index);
    }
}
