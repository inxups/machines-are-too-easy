package com.pixulse.machines.client.blueprint;

import com.pixulse.machines.client.gui.MateGuiRenderer;
import com.pixulse.machines.client.gui.MateGuiTheme;
import moddedmite.rustedironcore.api.keybinding.KeybindingV1;
import net.minecraft.Block;
import net.minecraft.FontRenderer;
import net.minecraft.GameSettings;
import net.minecraft.I18n;
import net.minecraft.Minecraft;
import net.minecraft.ScaledResolution;
import org.lwjgl.opengl.GL11;

public final class MultiblockBlueprintHud {
    private static final int MARGIN = 8;
    private static final int PAD_X = 8;
    private static final int PAD_Y = 7;

    private static final int STATUS_FORMED = 0x52D88A;
    private static final int STATUS_LOCKED = 0x4CD6C8;
    private static final int STATUS_SNAPPED = 0x68E3B5;
    private static final int STATUS_AIMING = 0xF2BA54;

    private static final int HINT_PLACE = 0x5CE1E6;
    private static final int HINT_ERROR = 0xFF6B6B;

    private MultiblockBlueprintHud() {
    }

    public static void render(float partialTicks) {
        if (!MultiblockBlueprintManager.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null || mc.thePlayer == null
                || mc.currentScreen != null || !Minecraft.isGuiEnabled()) {
            return;
        }
        MultiblockBlueprint blueprint = MultiblockBlueprintManager.active();
        if (blueprint == null) {
            return;
        }

        FontRenderer fr = mc.fontRenderer;
        ScaledResolution sr = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);

        String title = blueprint.title();
        String statusText;
        int statusColor;
        if (MultiblockBlueprintManager.isFormed()) {
            statusText = I18n.getString("mate.blueprint.status.formed");
            statusColor = STATUS_FORMED;
        } else if (MultiblockBlueprintManager.isLocked()) {
            statusText = I18n.getString("mate.blueprint.status.locked");
            statusColor = STATUS_LOCKED;
        } else if (MultiblockBlueprintManager.isSnappedToController()) {
            statusText = I18n.getString("mate.blueprint.status.snapped");
            statusColor = STATUS_SNAPPED;
        } else {
            statusText = I18n.getString("mate.blueprint.status.aiming");
            statusColor = STATUS_AIMING;
        }

        int total = Math.max(1, MultiblockBlueprintManager.totalParts());
        int placed = Math.min(total, MultiblockBlueprintManager.placedParts());
        int pct = (placed * 100) / total;
        int issues = MultiblockBlueprintManager.wrongParts() + MultiblockBlueprintManager.blockedAir();

        String progressText = I18n.getStringParams("mate.blueprint.progress", placed, total, pct);
        String issuesText = issues > 0 ? I18n.getStringParams("mate.blueprint.issues", issues) : "";

        int visLayer = MultiblockBlueprintManager.effectiveVisibleLayer();
        String layerText = switch (MultiblockBlueprintManager.layerMode()) {
            case ALL -> I18n.getStringParams("mate.blueprint.layer.all", blueprint.height());
            case AUTO -> I18n.getStringParams("mate.blueprint.layer.auto", visLayer + 1, blueprint.height());
            case SINGLE -> I18n.getStringParams("mate.blueprint.layer.single", visLayer + 1, blueprint.height());
        };
        if (blueprint.hasFrames()) {
            String frameName = I18n.getString(blueprint.advancedFrame()
                    ? "mate.blueprint.frame.advanced"
                    : "mate.blueprint.frame.basic");
            layerText = layerText + " · " + frameName;
        }

        String collapserText = null;
        int collapserColor = STATUS_AIMING;
        if (blueprint.isGraviticCollapser()) {
            int e = MultiblockBlueprintManager.energyHatches();
            int i = MultiblockBlueprintManager.itemHatches();
            int f = MultiblockBlueprintManager.fluidHatches();
            int p = MultiblockBlueprintManager.pylonsPlaced();
            collapserText = I18n.getStringParams("mate.blueprint.gravitic_hatches", e, i, f, p);
            boolean hatchesValid = e >= 1 && e <= 4 && i >= 1 && i <= 4 && f >= 1 && f <= 4;
            collapserColor = hatchesValid ? STATUS_FORMED : STATUS_AIMING;
        }

        String hintText = null;
        int hintColor = HINT_PLACE;
        MultiblockBlueprintManager.HoveredInfo hovered = MultiblockBlueprintManager.hovered();
        if (hovered != null) {
            MultiblockBlueprint.Cell cell = hovered.cell();
            if (hovered.state() == MultiblockBlueprintManager.HoverState.AIR_BLOCKED) {
                hintText = I18n.getString("mate.blueprint.hint.clear_air");
                hintColor = HINT_ERROR;
            } else {
                Block expected = blueprint.expectedBlock(cell, blueprint.advancedFrame());
                String name = expected != null ? expected.getLocalizedName() : "";
                if (hovered.state() == MultiblockBlueprintManager.HoverState.WRONG) {
                    hintText = I18n.getStringParams("mate.blueprint.hint.replace", name);
                    hintColor = HINT_ERROR;
                } else {
                    if (cell.flexibleRing()) {
                        name = name + I18n.getString("mate.blueprint.hint.ring_suffix");
                    }
                    hintText = I18n.getStringParams("mate.blueprint.hint.place", name);
                    hintColor = HINT_PLACE;
                }
            }
        }

        var missing = MultiblockBlueprintManager.missing;
        if (hintText == null && !missing.isEmpty() && !MultiblockBlueprintManager.isFormed()) {
            int index = (mc.thePlayer.ticksExisted / 40) % missing.size();
            var entry = missing.entrySet().stream().skip(index).findFirst().orElseThrow();
            hintText = I18n.getStringParams("mate.factory.missing", index + 1, missing.size(),
                    entry.getKey().getLocalizedName(), entry.getValue());
        }
        String kLock = keyLabel(MultiblockBlueprintManager.keyLock());
        String kRot = keyLabel(MultiblockBlueprintManager.keyRotate());
        String kUp = keyLabel(MultiblockBlueprintManager.keyLayerUp());
        String kDown = keyLabel(MultiblockBlueprintManager.keyLayerDown());
        String keys1 = I18n.getStringParams("mate.blueprint.keys.line1", kLock, kRot, kDown, kUp);
        String keys2 = blueprint.hasFrames()
                ? I18n.getStringParams("mate.blueprint.keys.line2_frame", kLock, kRot)
                : I18n.getStringParams("mate.blueprint.keys.line2_clear", kLock, kUp);

        int maxW = Math.max(142, fr.getStringWidth(title) + 10 + fr.getStringWidth(statusText));
        maxW = Math.max(maxW, fr.getStringWidth(progressText) + (issues > 0 ? 8 + fr.getStringWidth(issuesText) : 0));
        maxW = Math.max(maxW, fr.getStringWidth(layerText));
        if (collapserText != null) {
            maxW = Math.max(maxW, fr.getStringWidth(collapserText));
        }
        if (hintText != null) {
            maxW = Math.max(maxW, fr.getStringWidth(hintText));
        }
        maxW = Math.max(maxW, fr.getStringWidth(keys1));
        maxW = Math.max(maxW, fr.getStringWidth(keys2));

        int panelW = Math.min(sr.getScaledWidth() - 16, Math.max(158, maxW + PAD_X * 2));
        int panelH = PAD_Y * 2 + 12 + 11 + 7 + 11
                + (collapserText != null ? 11 : 0)
                + (hintText != null ? 11 : 0)
                + 5 + 10 + 10;

        int x = sr.getScaledWidth() - panelW - MARGIN;
        int y = MARGIN;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);

            MateGuiRenderer.drawPanel(mc, x, y, panelW, panelH);

            int curY = y + PAD_Y;
            int innerX = x + PAD_X;
            int innerW = panelW - PAD_X * 2;

            // Header
            fr.drawStringWithShadow(title, innerX, curY, MateGuiTheme.TEXT_BRIGHT);
            fr.drawStringWithShadow(statusText, x + panelW - PAD_X - fr.getStringWidth(statusText), curY, statusColor);
            curY += 12;

            // Progress text + error badge
            fr.drawStringWithShadow(progressText, innerX, curY, MateGuiTheme.TEXT_PRIMARY);
            if (issues > 0) {
                fr.drawStringWithShadow(issuesText, x + panelW - PAD_X - fr.getStringWidth(issuesText),
                        curY, HINT_ERROR);
            }
            curY += 10;

            // Progress bar
            float ratio = Math.max(0.0F, Math.min(1.0F, placed / (float) total));
            int barColor = issues > 0 ? 0xFFF2BA54
                    : (placed >= total ? 0xFF52D88A : MateGuiTheme.ENERGY_FILL);
            MateGuiRenderer.drawRoundedRect(innerX, curY, innerW, 4.0F, 2.0F, MateGuiTheme.TRACK_BG);
            if (ratio > 0.0F) {
                float fillW = Math.max(3.0F, innerW * ratio);
                MateGuiRenderer.drawRoundedRect(innerX, curY, fillW, 4.0F, 2.0F, barColor);
            }
            curY += 7;

            // Layer + frame info
            fr.drawStringWithShadow(layerText, innerX, curY, MateGuiTheme.TEXT_PRIMARY);
            curY += 11;

            // Gravitic Collapser hatch checklist
            if (collapserText != null) {
                fr.drawStringWithShadow(collapserText, innerX, curY, collapserColor);
                curY += 11;
            }

            // Crosshair block hint
            if (hintText != null) {
                fr.drawStringWithShadow(hintText, innerX, curY, hintColor);
                curY += 11;
            }

            // Divider & keybinding footer
            MateGuiRenderer.drawDivider(mc, innerX, curY + 1.0F, innerW);
            curY += 5;
            fr.drawStringWithShadow(keys1, innerX, curY, MateGuiTheme.TEXT_MUTED);
            curY += 10;
            fr.drawStringWithShadow(keys2, innerX, curY, MateGuiTheme.TEXT_MUTED);
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static String keyLabel(KeybindingV1 key) {
        return key == null ? "?" : GameSettings.getKeyDisplayString(key.getKey());
    }
}
