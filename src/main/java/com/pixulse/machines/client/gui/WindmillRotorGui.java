package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorContainer;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;

public final class WindmillRotorGui extends CoreContainerGui {
    private final WindmillRotorTile rotor;

    public WindmillRotorGui(EntityPlayer player, WindmillRotorTile rotor) {
        super(new WindmillRotorContainer(player, rotor), 176, 176);
        this.rotor = rotor;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("tile.windmill_rotor.name");
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float step = (xSize - 16.0F + 4.0F) / WindmillRotorTile.MAX_SAILS;
        for (int i = 0; i < WindmillRotorTile.MAX_SAILS; i++) {
            GuiRenderer.drawRoundedRect(guiLeft + 8 + step * i, guiTop + 40, step - 4, 6, 2,
                    i < rotor.sailCount() ? GuiTheme.ENERGY_FILL : GuiTheme.TRACK_BG);
        }
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        drawReading("item.wool_sail.name", rotor.sailCount() + " / " + WindmillRotorTile.MAX_SAILS, 25);
        drawReading("mate.windmill.rate", rotor.generationRate() + " RE/t", 57);
    }

    private void drawReading(String key, String value, int y) {
        guiFont.drawString(I18n.getString(key), 8, y, GuiTheme.TEXT_MUTED);
        guiFont.drawString(value, xSize - 8 - guiFont.getStringWidth(value), y, GuiTheme.TEXT_BRIGHT);
    }
}
