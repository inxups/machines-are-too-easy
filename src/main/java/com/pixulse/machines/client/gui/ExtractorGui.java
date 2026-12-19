package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.machine.extractor.ExtractorContainer;
import com.pixulse.machines.machine.extractor.ExtractorTile;
import com.pixulse.machines.recipe.ExtractionRecipe;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;

import java.util.List;

public final class ExtractorGui extends CoreContainerGui {
    private static final int WIDTH = 214;
    private static final int HEIGHT = 102;
    private static final int TANK_X = 12;
    private static final int ENERGY_X = WIDTH - 25;
    private static final int METER_Y = 28;
    private static final int METER_WIDTH = 13;
    private static final int METER_HEIGHT = 50;
    private static final int PROGRESS_X = 38;
    private static final int PROGRESS_Y = 61;
    private static final int PROGRESS_WIDTH = WIDTH - 2 * PROGRESS_X;
    private static final int PROGRESS_HEIGHT = 6;
    private final ExtractorContainer extractor;

    public ExtractorGui(EntityPlayer player, ExtractorTile tile) {
        this(new ExtractorContainer(player, tile));
    }

    private ExtractorGui(ExtractorContainer extractor) {
        super(extractor, WIDTH, HEIGHT);
        this.extractor = extractor;
    }

    @Override
    protected String getGuiTitle() {
        return I18n.getString("container.extractor");
    }

    @Override
    protected boolean showInventoryLabel() {
        return false;
    }

    @Override
    protected int getDividerY() {
        return 20;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        var fluid = extractor.fluid();
        GuiRenderer.drawFluidBar(mc, guiLeft + TANK_X, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT,
                extractor.fluidAmount() / (float) Math.max(1, extractor.fluidCapacity()),
                fluid, FluidSprites::drawTiled);
        GuiRenderer.drawEnergyBar(mc, guiLeft + ENERGY_X, guiTop + METER_Y, METER_WIDTH, METER_HEIGHT,
                extractor.energy() / (float) Math.max(1, extractor.energyCapacity()));
        GuiRenderer.drawProgressBar(mc, guiLeft + PROGRESS_X, guiTop + PROGRESS_Y,
                PROGRESS_WIDTH, PROGRESS_HEIGHT,
                extractor.progress() / (float) ExtractionRecipe.RUBBER.durationTicks(),
                ExtractionRecipe.RUBBER.output().colorArgb());
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        var status = extractor.status();
        if (status != ExtractorTile.Status.WAITING_LOG) {
            drawCentered(I18n.getString(status.translationKey()), 31, GuiTheme.TEXT_PRIMARY);
        }
        if (extractor.fluidCapacity() == 0) {
            drawCentered(I18n.getString("mate.gui.extractor.structure"), 44, GuiTheme.TEXT_MUTED);
        }
        int percent = extractor.progress() * 100 / ExtractionRecipe.RUBBER.durationTicks();
        drawCentered(I18n.getStringParams("mate.gui.progress", percent), 73, GuiTheme.TEXT_MUTED);

        drawLabel(I18n.getString("mate.gui.extractor.tank"), TANK_X + METER_WIDTH / 2, 83,
                GuiTheme.TEXT_MUTED);
        drawLabel("RE", ENERGY_X + METER_WIDTH / 2, 83, GuiTheme.TEXT_MUTED);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(TANK_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            var fluid = extractor.fluid();
            String text;
            if (extractor.fluidCapacity() == 0) {
                text = I18n.getString("mate.gui.extractor.tank_unavailable");
            } else if (fluid == null || extractor.fluidAmount() == 0) {
                text = I18n.getStringParams("mate.gui.fluid_empty", extractor.fluidCapacity());
            } else {
                text = I18n.getStringParams("mate.gui.fluid", I18n.getString(fluid.translationKey()),
                        extractor.fluidAmount(), extractor.fluidCapacity());
            }
            drawHoverTooltip(List.of(text), mouseX, mouseY);
        } else if (isMouseInLocalRect(ENERGY_X, METER_Y, METER_WIDTH, METER_HEIGHT, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy",
                    extractor.energy(), extractor.energyCapacity())), mouseX, mouseY);
        } else if (isMouseInLocalRect(PROGRESS_X, PROGRESS_Y, PROGRESS_WIDTH, PROGRESS_HEIGHT, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy_rate",
                    ExtractionRecipe.RUBBER.energyPerTick())), mouseX, mouseY);
        }
    }

    private void drawCentered(String text, int y, int color) {
        drawLabel(text, WIDTH / 2, y, color);
    }

    private void drawLabel(String text, int x, int y, int color) {
        guiFont.drawString(text, x - guiFont.getStringWidth(text) / 2, y, color);
    }
}
