package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelContainer;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class KineticFlywheelGui extends CoreContainerGui {
    private final KineticFlywheelContainer wheel;

    public KineticFlywheelGui(EntityPlayer player, KineticFlywheelTile tile) {
        this(new KineticFlywheelContainer(player, tile));
    }

    private KineticFlywheelGui(KineticFlywheelContainer wheel) {
        super(wheel, 176, 176 + KineticFlywheelContainer.EXTRA_HEIGHT);
        this.wheel = wheel;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("mate.flywheel.title");
    }

    private String state() {
        if (wheel.input() > wheel.output()) return "charging";
        if (wheel.output() > wheel.input()) return "discharging";
        if (wheel.input() > 0) return "passing";
        return wheel.energy() > 0 ? "coasting" : "stopped";
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float charge = wheel.energy() / (float) wheel.capacity();
        GuiRenderer.drawProgressBar(mc, guiLeft + 8, guiTop + 35, 160, 6, charge, GuiTheme.ENERGY_FILL);
        // Quarter marks coincide with the friction thresholds.
        for (int i = 1; i < 4; i++) {
            GuiRenderer.drawRoundedRect(guiLeft + 8 + 40 * i, guiTop + 35, 1, 6, 0, GuiTheme.PANEL_BG);
        }
        // Tachometer with a 120-degree sweep and a moving needle.
        int rpm = wheel.rpm();
        for (int i = 0; i <= 12; i++) {
            double a = Math.toRadians(30 + 10 * i);
            float x = (float) (guiLeft + 44 - Math.cos(a) * 28);
            float y = (float) (guiTop + 107 - Math.sin(a) * 28);
            GuiRenderer.drawRoundedRect(x - 1, y - 1, 2, 2, 1,
                    i * 10 <= rpm ? GuiTheme.ENERGY_FILL : GuiTheme.TRACK_BG);
        }
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(guiLeft + 44, guiTop + 107, 0);
            GL11.glRotatef(-60 + 120F * rpm / KineticFlywheelTile.MAX_RPM, 0, 0, 1);
            GuiRenderer.drawRoundedRect(-1, -24, 2, 24, 1, GuiTheme.FLAME_FILL);
            GuiRenderer.drawRoundedRect(-2, -2, 4, 4, 2, GuiTheme.ARROW_FILL);
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        right(I18n.getString("mate.flywheel." + state()), 168, 7, GuiTheme.TEXT_MUTED);
        guiFont.drawString(wheel.energy() + " / " + wheel.capacity() + " RE",
                8, 22, GuiTheme.TEXT_BRIGHT);
        right(wheel.energy() * 100 / wheel.capacity() + "%", 168, 22, GuiTheme.TEXT_BRIGHT);
        reading("input", wheel.input() + " RE/t", 8, 48);
        reading("output", wheel.output() + " RE/t", 93, 48);
        int net = wheel.input() - wheel.output();
        reading("net", (net > 0 ? "+" : "") + net + " RE/t", 8, 63);
        reading("speed", wheel.rpm() + " RPM", 93, 82);
        reading("limit", wheel.rate() + " RE/t", 93, 97);
        reading("loss", wheel.loss() + " RE/s", 93, 63);
    }

    private void reading(String key, String value, int x, int y) {
        guiFont.drawString(I18n.getString("mate.flywheel." + key), x, y, GuiTheme.TEXT_MUTED);
        right(value, x + 75, y, GuiTheme.TEXT_BRIGHT);
    }

    private void right(String value, int edge, int y, int color) {
        guiFont.drawString(value, edge - guiFont.getStringWidth(value), y, color);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(8, 44, 160, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.flywheel.ports"),
                    I18n.getStringParams("mate.flywheel.rate", wheel.rate())), mouseX, mouseY);
        } else if (isMouseInLocalRect(8, 20, 160, 23, mouseX, mouseY)
                || isMouseInLocalRect(93, 60, 75, 15, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.flywheel.friction")), mouseX, mouseY);
        }
    }
}
