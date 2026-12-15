package com.pixulse.machines.client.gui;

import com.pixulse.machines.client.MateDisplay;
import net.minecraft.Container;
import net.minecraft.GuiContainer;
import net.minecraft.I18n;
import net.minecraft.RenderHelper;
import net.minecraft.ScaledResolution;
import net.minecraft.Slot;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.List;

public abstract class MateContainerGui extends GuiContainer {
    protected final MateGuiFont guiFont = new MateGuiFont();

    private int guiScale;
    private boolean pixelScaleAvailable;
    private float pixelScale;

    public enum SlotStyle {
        NORMAL,
        OUTPUT,
        ACCENT
    }

    protected MateContainerGui(Container container, int xSize, int ySize) {
        super(container);
        this.xSize = xSize;
        this.ySize = ySize;
    }

    @Override
    public void initGui() {
        super.initGui();
        ScaledResolution resolution = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
        guiScale = resolution.getScaleFactor();
        updateFontScale();
    }

    private void updateFontScale() {
        pixelScaleAvailable = MateDisplay.hasPixelScale();
        pixelScale = MateDisplay.scale();
        guiFont.init(fontRenderer, MateDisplay.pixels(guiScale));
    }

    @Override
    public void onGuiClosed() {
        guiFont.close();
        super.onGuiClosed();
    }

    @Override
    public void drawWorldBackground(int tint) {
        if (mc != null && mc.theWorld != null) {
            drawGradientRect(0, 0, width, height, MateGuiTheme.SCRIM_TOP, MateGuiTheme.SCRIM_BOTTOM);
        } else {
            drawBackground(tint);
        }
    }

    @Override
    protected void drawGradientRect(int left, int top, int right, int bottom, int startColor, int endColor) {
        if (startColor == 0x80FFFFFF && endColor == 0x80FFFFFF && (right - left) == 16 && (bottom - top) == 16) {
            MateGuiRenderer.drawRoundedRect(left - 1.0F, top - 1.0F, 18.0F, 18.0F,
                    MateGuiTheme.SLOT_RADIUS, MateGuiTheme.SLOT_HOVER);
            return;
        }
        super.drawGradientRect(left, top, right, bottom, startColor, endColor);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Moving the window to another display need not trigger a resize.
        if (pixelScale != MateDisplay.scale() || pixelScaleAvailable != MateDisplay.hasPixelScale()) {
            updateFontScale();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (mc != null && mc.thePlayer != null && mc.thePlayer.inventory.getItemStack() == null) {
            Slot hovered = getSlotThatMouseIsOver(mouseX, mouseY);
            if (hovered == null || !hovered.getHasStack()) {
                drawOverlayTooltips(mouseX, mouseY);
            }
        }
    }

    @Override
    protected final void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        MateGuiRenderer.drawPanel(mc, guiLeft, guiTop, xSize, ySize);

        int dividerY = getDividerY();
        if (dividerY >= 0) {
            MateGuiRenderer.drawDivider(mc, guiLeft + 8.0F, guiTop + dividerY, xSize - 16.0F);
        }

        if (inventorySlots != null && inventorySlots.inventorySlots != null) {
            for (Object obj : inventorySlots.inventorySlots) {
                if (!(obj instanceof Slot slot)) {
                    continue;
                }
                if (!showSlotBackground(slot)) continue;
                SlotStyle style = getSlotStyle(slot);
                boolean emphasized = style == SlotStyle.OUTPUT;
                int borderArgb = switch (style) {
                    case OUTPUT -> MateGuiTheme.SLOT_OUTPUT_BORDER;
                    case ACCENT -> MateGuiTheme.SLOT_ACCENT_BORDER;
                    case NORMAL -> MateGuiTheme.SLOT_BORDER;
                };
                MateGuiRenderer.drawSlot(mc, guiLeft + slot.xDisplayPosition, guiTop + slot.yDisplayPosition,
                        emphasized, borderArgb);
            }
        }

        drawMachineBackground(partialTicks, mouseX, mouseY);
    }

    @Override
    protected final void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = getGuiTitle();
        if (title != null && !title.isEmpty()) {
            guiFont.drawString(title, 8, 7, MateGuiTheme.TEXT_PRIMARY);
        }
        if (showInventoryLabel()) {
            guiFont.drawString(I18n.getString("container.inventory"), 8, getInventoryLabelY(),
                    MateGuiTheme.TEXT_MUTED);
        }
        drawMachineForeground(mouseX, mouseY);
    }

    @Override
    @SuppressWarnings("rawtypes")
    protected void func_102021_a(List lines, int mouseX, int mouseY, boolean firstLineGap) {
        if (lines == null || lines.isEmpty()) {
            return;
        }

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);

        int maxWidth = 0;
        for (Object lineObj : lines) {
            int lineWidth = guiFont.getStringWidth(String.valueOf(lineObj));
            if (lineWidth > maxWidth) {
                maxWidth = lineWidth;
            }
        }

        int totalHeight = 8;
        if (lines.size() > 1) {
            totalHeight += (firstLineGap ? 2 : 0) + (lines.size() - 1) * 10;
        }

        int tx = mouseX + 12;
        int ty = mouseY - 12;
        if (tx + maxWidth + 6 > width) {
            tx = mouseX - 16 - maxWidth;
        }
        if (tx < 6) {
            tx = 6;
        }
        if (ty + totalHeight + 6 > height) {
            ty = height - totalHeight - 6;
        }
        if (ty < 6) {
            ty = 6;
        }

        this.zLevel = 300.0F;
        itemRenderer.zLevel = 300.0F;

        MateGuiRenderer.drawTooltipBox(mc, tx - 4.0F, ty - 4.0F, maxWidth + 8.0F, totalHeight + 8.0F, 300.0F);

        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, 0.0F, 300.0F);
        int lineY = ty;
        for (int i = 0; i < lines.size(); i++) {
            String text = String.valueOf(lines.get(i));
            guiFont.drawStringWithShadow(text, tx, lineY, MateGuiTheme.TEXT_PRIMARY);
            if (i == 0 && firstLineGap) {
                lineY += 2;
            }
            lineY += 10;
        }
        GL11.glPopMatrix();

        this.zLevel = 0.0F;
        itemRenderer.zLevel = 0.0F;

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        RenderHelper.enableStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
    }

    protected String fitLabel(String text, int width) {
        if (guiFont.getStringWidth(text) <= width) return text;
        int n = text.length();
        while (n > 0 && guiFont.getStringWidth(text.substring(0, n) + "...") > width) n--;
        return text.substring(0, n) + "...";
    }

    protected void menuButton(int x, int y, int w, int h, String text, boolean selected, int mx, int my) {
        MateGuiRenderer.drawButton(mc, guiLeft + x, guiTop + y, w, h,
                isMouseInLocalRect(x, y, w, h, mx, my), selected);
        String label = fitLabel(text, w - 4);
        guiFont.drawString(label, guiLeft + x + (w - guiFont.getStringWidth(label)) / 2,
                guiTop + y + (h - 8) / 2, selected ? 0x7CE4CF : MateGuiTheme.TEXT_PRIMARY);
    }

    protected void sendButton(int action) {
        mc.playerController.sendEnchantPacket(inventorySlots.windowId, action);
    }

    protected abstract String getGuiTitle();

    protected boolean showInventoryLabel() {
        return true;
    }

    protected int getDividerY() {
        return ySize - 97;
    }

    protected int getInventoryLabelY() {
        return ySize - 92;
    }

    protected boolean showSlotBackground(Slot slot) { return true; }

    protected SlotStyle getSlotStyle(Slot slot) {
        return SlotStyle.NORMAL;
    }

    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
    }

    protected void drawMachineForeground(int mouseX, int mouseY) {
    }

    protected void drawOverlayTooltips(int mouseX, int mouseY) {
    }

    protected void drawHoverTooltip(List<String> lines, int mouseX, int mouseY) {
        func_102021_a(lines, mouseX, mouseY, false);
    }

    protected boolean isMouseInLocalRect(int localX, int localY, int w, int h, int mouseX, int mouseY) {
        return mouseX >= guiLeft + localX
                && mouseX < guiLeft + localX + w
                && mouseY >= guiTop + localY
                && mouseY < guiTop + localY + h;
    }
}
