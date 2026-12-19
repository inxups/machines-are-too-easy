package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterContainer;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class GraviticTransmitterGui extends CoreContainerGui {
    private static final int ENERGY_X = 152;
    private static final int METER_Y = 20;
    private static final int METER_W = 12;
    private static final int METER_H = 50;

    private static final int BTN_X = 8;
    private static final int BTN_Y = 62;
    private static final int BTN_W = 84;
    private static final int BTN_H = 14;

    private final GraviticTransmitterContainer transmitter;

    public GraviticTransmitterGui(EntityPlayer player, GraviticTransmitterTile tile) {
        this(new GraviticTransmitterContainer(player, tile));
    }

    private GraviticTransmitterGui(GraviticTransmitterContainer transmitter) {
        super(transmitter, 176, 176);
        this.transmitter = transmitter;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.gravitic_transmitter");
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        return slot.slotNumber == 0 ? SlotStyle.ACCENT : SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float ratio = transmitter.energy() / (float) Math.max(1, transmitter.energyCapacity());
        GuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_W, METER_H, ratio);

        boolean hovered = isMouseInLocalRect(BTN_X, BTN_Y, BTN_W, BTN_H, mouseX, mouseY);
        GuiRenderer.drawButton(mc, guiLeft + BTN_X, guiTop + BTN_Y, BTN_W, BTN_H, hovered, false);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        int geo = transmitter.detectedTier();
        String geoText = geo >= GraviticTier.TIER_2
                ? I18n.getString(GraviticTier.translationKey(geo))
                : I18n.getString("mate.transmitter.bad_geology");
        guiFont.drawString(geoText, 8, 22, geo >= GraviticTier.TIER_2
                ? GraviticTier.glowColorArgb(geo) : 0xFFF87171);

        int anchored = transmitter.anchoredTier();
        if (anchored >= GraviticTier.TIER_2) {
            guiFont.drawString(I18n.getStringParams("mate.transmitter.anchored",
                    transmitter.boundPylons()), 8, 34, GuiTheme.TEXT_PRIMARY);
        } else {
            int cost = GraviticTier.ignitionCost(geo);
            guiFont.drawString(I18n.getStringParams("mate.transmitter.ignition",
                    transmitter.energy(), cost), 8, 34, GuiTheme.TEXT_MUTED);
        }

        if (!transmitter.isHeadroomOk()) {
            guiFont.drawString(I18n.getString("mate.transmitter.blocked_rift"), 8, 46, 0xFFF87171);
        } else {
            guiFont.drawString(I18n.getString("mate.transmitter.card_hint"), 8, 46, GuiTheme.TEXT_MUTED);
        }

        String btnLabel = I18n.getString("mate.transmitter.reset");
        int lw = guiFont.getStringWidth(btnLabel);
        guiFont.drawString(btnLabel, BTN_X + (BTN_W - lw) / 2, BTN_Y + 3, GuiTheme.TEXT_PRIMARY);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && isMouseInLocalRect(BTN_X, BTN_Y, BTN_W, BTN_H, mouseX, mouseY)) {
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, GraviticTransmitterContainer.BTN_RESET_LINK);
            mc.sndManager.playSoundFX("random.click", 1.0F, 1.0F);
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_W, METER_H, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy",
                    transmitter.energy(), transmitter.energyCapacity())), mouseX, mouseY);
        } else if (isMouseInLocalRect(128, 30, 16, 16, mouseX, mouseY) && !inventorySlots.getSlot(0).getHasStack()) {
            drawHoverTooltip(List.of(I18n.getString("mate.transmitter.card_hint")), mouseX, mouseY);
        }
    }
}
