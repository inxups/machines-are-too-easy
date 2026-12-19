package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.ArrayList;
import java.util.List;

public final class BasicAlloyFurnaceGui extends CoreContainerGui {
    private static final int ARROW_X = 86;
    private static final int ARROW_Y = 26;
    private static final int ARROW_W = 22;
    private static final int ARROW_H = 12;

    private static final int HEAT_PANEL_X = 14;
    private static final int HEAT_PANEL_Y = 51;
    private static final int HEAT_PANEL_W = 148;
    private static final int HEAT_PANEL_H = 21;

    private static final int COLOR_HEAT_LAVA = 0xFFE06C3A;
    private static final int COLOR_HEAT_MANTLE = 0xFFF2A141;
    private static final int COLOR_HEAT_CORE = 0xFFFF4F3B;
    private static final int COLOR_HEAT_WARNING = 0xFFE8845A;

    private final BasicAlloyFurnaceTile tile;

    public BasicAlloyFurnaceGui(EntityPlayer player, BasicAlloyFurnaceTile tile) {
        super(new BasicAlloyFurnaceContainer(player, tile), 176, 176);
        this.tile = tile;
    }

    @Override
    protected String getGuiTitle() {
        return tile.hasCustomName()
                ? tile.getCustomNameOrUnlocalized()
                : I18n.getString(tile.getCustomNameOrUnlocalized());
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (slot.slotNumber == BasicAlloyFurnaceTile.SLOT_OUTPUT) {
            return SlotStyle.OUTPUT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        float cookRatio = tile.cookTimeTotal > 0 ? tile.cookTime / (float) tile.cookTimeTotal : 0.0F;
        GuiRenderer.drawProgressArrow(mc, guiLeft + ARROW_X, guiTop + ARROW_Y, ARROW_W, ARROW_H, cookRatio);

        float panelX = guiLeft + HEAT_PANEL_X;
        float panelY = guiTop + HEAT_PANEL_Y;
        GuiRenderer.drawRoundedRect(panelX, panelY, HEAT_PANEL_W, HEAT_PANEL_H, 3.0F, GuiTheme.SLOT_BG);
        GuiRenderer.drawRoundedRectOutline(panelX, panelY, HEAT_PANEL_W, HEAT_PANEL_H, 3.0F,
                GuiRenderer.getHairline(mc), GuiTheme.SLOT_BORDER);

        GuiRenderer.drawFlame(mc, guiLeft + 20.0F, guiTop + 55.0F, 12.0F,
                tile.heatLevel > 0 ? 1.0F : 0.0F, heatColor(tile.heatLevel));

        for (int i = 0; i < BasicAlloyFurnaceTile.MAX_HEAT_LEVEL; i++) {
            int segLevel = i + 1;
            int segColor = tile.heatLevel >= segLevel ? heatColor(segLevel) : GuiTheme.TRACK_BG;
            GuiRenderer.drawRoundedRect(guiLeft + 122.0F + i * 12.0F, guiTop + 58.0F, 10.0F, 7.0F, 1.5F, segColor);
        }
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        String source = I18n.getString(BasicAlloyFurnaceTile.heatSourceTranslationKey(tile.heatLevel));
        String status = I18n.getStringParams("mate.gui.heat_status", tile.heatLevel, source);
        AlloyRecipeRegistry.MatchResult match = tile.currentMatch();
        int color;
        if (match != null && tile.heatLevel < match.recipe().minHeatLevel()) {
            color = COLOR_HEAT_WARNING;
        } else if (tile.heatLevel == 0) {
            color = GuiTheme.TEXT_MUTED;
        } else {
            color = GuiTheme.TEXT_PRIMARY;
        }
        guiFont.drawString(status, 36, 58, color);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        AlloyRecipeRegistry.MatchResult match = tile.currentMatch();
        if (isMouseInLocalRect(HEAT_PANEL_X, HEAT_PANEL_Y, HEAT_PANEL_W, HEAT_PANEL_H, mouseX, mouseY)) {
            List<String> lines = new ArrayList<>();
            String source = I18n.getString(BasicAlloyFurnaceTile.heatSourceTranslationKey(tile.heatLevel));
            lines.add(I18n.getStringParams("mate.gui.heat_level_detail",
                    tile.heatLevel, BasicAlloyFurnaceTile.MAX_HEAT_LEVEL, source));
            if (match != null && tile.heatLevel < match.recipe().minHeatLevel()) {
                int req = match.recipe().minHeatLevel();
                String reqSource = I18n.getString(BasicAlloyFurnaceTile.heatSourceTranslationKey(req));
                lines.add(I18n.getStringParams("mate.gui.heat_required", req, reqSource));
            }
            lines.add(I18n.getString("mate.gui.heat_source_hint"));
            drawHoverTooltip(lines, mouseX, mouseY);
            return;
        }

        if (isMouseInLocalRect(ARROW_X - 2, ARROW_Y - 2, ARROW_W + 4, ARROW_H + 4, mouseX, mouseY)) {
            if (tile.cookTime > 0 && tile.cookTimeTotal > 0) {
                int pct = Math.min(100, tile.cookTime * 100 / tile.cookTimeTotal);
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.progress", pct)), mouseX, mouseY);
            } else if (match != null && tile.heatLevel < match.recipe().minHeatLevel()) {
                int req = match.recipe().minHeatLevel();
                String reqSource = I18n.getString(BasicAlloyFurnaceTile.heatSourceTranslationKey(req));
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.heat_required", req, reqSource)),
                        mouseX, mouseY);
            }
        }
    }

    private static int heatColor(int level) {
        return switch (level) {
            case BasicAlloyFurnaceTile.HEAT_LEVEL_LAVA -> COLOR_HEAT_LAVA;
            case BasicAlloyFurnaceTile.HEAT_LEVEL_MANTLE -> COLOR_HEAT_MANTLE;
            case BasicAlloyFurnaceTile.HEAT_LEVEL_CORE -> COLOR_HEAT_CORE;
            default -> GuiTheme.TRACK_BG;
        };
    }
}
