package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorContainer;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;

public final class WaterWheelGui extends CoreContainerGui {
    private final WaterWheelTile rotor;

    public WaterWheelGui(EntityPlayer player, WaterWheelTile rotor) {
        super(new WindmillRotorContainer(player, rotor), 176, 176);
        this.rotor = rotor;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("tile.water_wheel.name");
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        if (rotor.radius() == 0) return;
        float ratio = rotor.generationRate() / (float) rotor.capacity();
        GuiRenderer.drawRoundedRect(guiLeft + 8, guiTop + 40, 160, 6, 2, GuiTheme.TRACK_BG);
        GuiRenderer.drawRoundedRect(guiLeft + 8, guiTop + 40, 160 * ratio, 6, 2, GuiTheme.ENERGY_FILL);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        if (rotor.radius() == 0) {
            for (int i = 0; i < 3; i++) {
                guiFont.drawString(I18n.getString("mate.wheel.build" + i), 8, 24 + i * 17, GuiTheme.TEXT_PRIMARY);
            }
            return;
        }
        int size = 2 * rotor.radius() + 1;
        drawReading("mate.wheel.size", size + " x " + size, 24);
        drawReading("mate.wheel." + rotor.state(), rotor.generationRate() + " RE/t", 56);
    }

    private void drawReading(String key, String value, int y) {
        guiFont.drawString(I18n.getString(key), 8, y, GuiTheme.TEXT_MUTED);
        guiFont.drawString(value, xSize - 8 - guiFont.getStringWidth(value), y, GuiTheme.TEXT_BRIGHT);
    }
}
