package com.pixulse.machines.client.gui;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserContainer;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticItemHatchTile;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.ArrayList;
import java.util.List;

public final class GraviticCollapserGui extends MateContainerGui {
    private static final int WIDTH = 196;
    private static final int HEIGHT = 192;

    private static final int RADAR_X = 8;
    private static final int RADAR_Y = 22;
    private static final int RADAR_W = 50;
    private static final int RADAR_H = 50;

    private static final int ARROW_X = 107;
    private static final int ARROW_Y = 38;
    private static final int ARROW_W = 22;
    private static final int ARROW_H = 12;

    private static final int FLUID_X = 158;
    private static final int ENERGY_X = 176;
    private static final int METER_Y = 22;
    private static final int METER_W = 12;
    private static final int METER_H = 48;

    private final GraviticCollapserContainer collapser;

    public GraviticCollapserGui(EntityPlayer player, GraviticCollapserTile tile) {
        this(new GraviticCollapserContainer(player, tile));
    }

    private GraviticCollapserGui(GraviticCollapserContainer collapser) {
        super(collapser, WIDTH, HEIGHT);
        this.collapser = collapser;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.gravitic_collapser");
    }

    @Override
    protected int getDividerY() {
        return 95;
    }

    @Override
    protected int getInventoryLabelY() {
        return 100;
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (collapser.hasHatchSlots()
                && slot.slotNumber >= GraviticItemHatchTile.INPUT_SLOTS
                && slot.slotNumber < GraviticItemHatchTile.INVENTORY_SIZE) {
            return SlotStyle.OUTPUT;
        }
        return SlotStyle.NORMAL;
    }

    public MATEFluid hoveredTankFluid(int mouseX, int mouseY) {
        return isMouseInLocalRect(FLUID_X, METER_Y, METER_W, METER_H, mouseX, mouseY)
                && collapser.fluidAmount() > 0 ? collapser.fluid() : null;
    }

    public int hoveredTankFluidAmount(int mouseX, int mouseY) {
        return hoveredTankFluid(mouseX, mouseY) != null ? collapser.fluidAmount() : 0;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        drawRadar();

        float ratio = collapser.targetEnergy() > 0
                ? collapser.progressEnergy() / (float) collapser.targetEnergy()
                : 0.0F;
        MateGuiRenderer.drawProgressArrow(mc, guiLeft + ARROW_X, guiTop + ARROW_Y, ARROW_W, ARROW_H, ratio);

        MATEFluid fluid = collapser.fluid();
        float fluidRatio = fluid == null ? 0.0F
                : collapser.fluidAmount() / (float) Math.max(1, collapser.fluidCapacity());
        MateGuiRenderer.drawFluidBar(mc, guiLeft + FLUID_X, guiTop + METER_Y, METER_W, METER_H,
                fluidRatio, fluid == null ? 0 : fluid.colorArgb(), fluid == null ? 0 : fluid.highlightArgb());

        float energyRatio = collapser.energy() / (float) Math.max(1, collapser.energyCapacity());
        MateGuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_W, METER_H, energyRatio);
    }

    private void drawRadar() {
        float rx = guiLeft + RADAR_X;
        float ry = guiTop + RADAR_Y;
        MateGuiRenderer.drawRoundedRect(rx, ry, RADAR_W, RADAR_H, MateGuiTheme.SLOT_RADIUS, MateGuiTheme.SLOT_BG);
        MateGuiRenderer.drawRoundedRectOutline(rx, ry, RADAR_W, RADAR_H, MateGuiTheme.SLOT_RADIUS,
                MateGuiRenderer.getHairline(mc), MateGuiTheme.SLOT_BORDER);

        float cx = rx + RADAR_W * 0.5F;
        float cy = ry + RADAR_H * 0.5F;
        int centerColor = collapser.linkedCount() >= GraviticCollapserTile.MAX_PYLONS
                ? GraviticTier.primaryColorArgb(collapser.activeTier())
                : 0xFF55555E;
        MateGuiRenderer.drawRoundedRect(cx - 4, cy - 4, 8, 8, 4, centerColor);

        float radius = 17.0F;
        for (int i = 0; i < GraviticCollapserTile.MAX_PYLONS; i++) {
            int t = collapser.pylonTier(i);
            double rad = Math.toRadians(collapser.pylonAngleDeg(i));
            float px = cx + (float) Math.cos(rad) * radius;
            float py = cy + (float) Math.sin(rad) * radius;
            int color = t > 0 ? GraviticTier.glowColorArgb(t) : 0xFF34343B;
            MateGuiRenderer.drawRoundedRect(px - 2.5F, py - 2.5F, 5, 5, 2.5F, color);
        }
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        String tierLabel = collapser.linkedCount() < GraviticCollapserTile.MAX_PYLONS
                ? I18n.getStringParams("mate.gui.gravitic.pylons", collapser.linkedCount(), GraviticCollapserTile.MAX_PYLONS)
                : I18n.getString(GraviticTier.translationKey(collapser.activeTier()));
        int tierColor = collapser.linkedCount() < GraviticCollapserTile.MAX_PYLONS
                ? MateGuiTheme.TEXT_MUTED
                : GraviticTier.glowColorArgb(collapser.activeTier());
        guiFont.drawString(tierLabel, 8, 74, tierColor);

        String resText = I18n.getStringParams("mate.gui.gravitic.resonance",
                String.format("%.1f", collapser.resonancePermille() / 10.0F));
        guiFont.drawString(resText, 8, 84, MateGuiTheme.TEXT_MUTED);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(RADAR_X, RADAR_Y, RADAR_W, RADAR_H, mouseX, mouseY)) {
            List<String> lines = new ArrayList<>();
            lines.add(I18n.getStringParams("mate.gui.gravitic.pylons",
                    collapser.linkedCount(), GraviticCollapserTile.MAX_PYLONS));
            if (collapser.blockedPylons() > 0) {
                lines.add(I18n.getStringParams("mate.gui.gravitic.blocked", collapser.blockedPylons()));
            }
            if (collapser.linkedCount() >= GraviticCollapserTile.MAX_PYLONS) {
                lines.add(I18n.getString(collapser.isSymmetric()
                        ? "mate.gui.gravitic.symmetric"
                        : "mate.gui.gravitic.asymmetric"));
                if (collapser.isTriRealmConvergence()) {
                    lines.add(I18n.getString("mate.gui.gravitic.convergence"));
                }
            }
            drawHoverTooltip(lines, mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(FLUID_X, METER_Y, METER_W, METER_H, mouseX, mouseY)) {
            MATEFluid fluid = collapser.fluid();
            String msg = fluid == null || collapser.fluidAmount() <= 0
                    ? I18n.getStringParams("mate.gui.fluid_empty", collapser.fluidCapacity())
                    : I18n.getStringParams("mate.gui.fluid",
                            I18n.getString(fluid.translationKey()), collapser.fluidAmount(), collapser.fluidCapacity());
            drawHoverTooltip(List.of(msg), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_W, METER_H, mouseX, mouseY)) {
            drawHoverTooltip(List.of(
                    I18n.getStringParams("mate.gui.energy", collapser.energy(), collapser.energyCapacity()),
                    I18n.getStringParams("mate.gui.gravitic.incoming", collapser.incomingRate())
            ), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(ARROW_X, ARROW_Y, ARROW_W, ARROW_H, mouseX, mouseY)) {
            if (collapser.targetEnergy() > 0) {
                int pct = Math.min(100, (int) (collapser.progressEnergy() * 100L / collapser.targetEnergy()));
                drawHoverTooltip(List.of(
                        I18n.getStringParams("mate.gui.progress", pct),
                        I18n.getStringParams("mate.gui.energy", collapser.progressEnergy(), collapser.targetEnergy())
                ), mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
        }
    }
}
