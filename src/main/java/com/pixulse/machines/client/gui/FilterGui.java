package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.pipe.FilterContainer;
import net.minecraft.I18n;
import org.lwjgl.input.Mouse;

import java.util.List;

public final class FilterGui extends CoreContainerGui {
    private static final MATEFluid[] FLUIDS = MATEFluid.values();
    private static final int ROWS = 6;
    private static final int PAGES = (FLUIDS.length + ROWS - 1) / ROWS;
    private final FilterContainer menu;
    private int page;

    public FilterGui(FilterContainer menu) {
        super(menu, 176, 176);
        this.menu = menu;
    }

    @Override protected boolean showInventoryLabel() { return false; }
    @Override protected int getDividerY() { return -1; }

    @Override
    protected String getGuiTitle() {
        return I18n.getString(menu.extracting() ? "mate.filter.out" : "mate.filter.in");
    }

    private String current() {
        if (menu.fluid() != null) return I18n.getString(menu.fluid().translationKey());
        var sample = menu.sample();
        return sample == null ? I18n.getString("mate.filter.open") : sample.getDisplayName();
    }

    @Override
    protected void drawMachineBackground(float partial, int mx, int my) {
        if (!menu.extracting()) menuButton(94,4,27,14,"P"+menu.priority(),menu.priority()<2,mx,my);
        menuButton(124, 4, 44, 14, I18n.getString("mate.filter.clear"), false, mx, my);
        menuButton(8, 35, 22, 14, "-", false, mx, my);
        menuButton(146, 35, 22, 14, "+", false, mx, my);
        if (!menu.liquid()) return;
        for (int i = 0; i < ROWS; i++) {
            int id = page * ROWS + i;
            if (id >= FLUIDS.length) break;
            menuButton(8, 54 + i * 16, 160, 14, I18n.getString(FLUIDS[id].translationKey()),
                    menu.fluid() == FLUIDS[id], mx, my);
        }
        menuButton(8, 154, 34, 15, "<", false, mx, my);
        menuButton(134, 154, 34, 15, ">", false, mx, my);
    }

    @Override
    protected void drawMachineForeground(int mx, int my) {
        guiFont.drawString(fitLabel(current(), 160), 8, 22, 0x7CE4CF);
        String stock = menu.stock() == 0 ? I18n.getString("mate.filter.full")
                : I18n.getString(menu.extracting() ? "mate.filter.reserve" : "mate.filter.stock") + " " + menu.stock() + (menu.liquid() ? " mB" : "");
        String label = menu.extracting() && menu.stock() == 0 ? I18n.getString("mate.filter.source") : stock;
        guiFont.drawString(label, 88 - guiFont.getStringWidth(label) / 2, 38, GuiTheme.TEXT_MUTED);
        if (menu.liquid()) {
            String number = (page + 1) + " / " + PAGES;
            guiFont.drawString(number, 88 - guiFont.getStringWidth(number) / 2, 158, GuiTheme.TEXT_PRIMARY);
        } else {
            guiFont.drawString(I18n.getString("mate.filter.pick"), 8, 63, GuiTheme.TEXT_PRIMARY);
            guiFont.drawString(I18n.getString("mate.filter.copy"), 8, 77, GuiTheme.TEXT_MUTED);
        }
    }

    @Override
    protected void drawOverlayTooltips(int mx, int my) {
        if (isMouseInLocalRect(8, 35, 160, 14, mx, my))
            drawHoverTooltip(List.of(I18n.getString(menu.extracting() ? "mate.filter.keep" : "mate.filter.tip")), mx, my);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        if (menu.liquid()) page = Math.floorMod(page - Integer.signum(Mouse.getEventDWheel()), PAGES);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        if (!menu.extracting() && isMouseInLocalRect(94,4,27,14,mx,my)) sendButton(FilterContainer.PRIORITY);
        if (isMouseInLocalRect(124, 4, 44, 14, mx, my)) sendButton(FilterContainer.CLEAR);
        if (isMouseInLocalRect(8, 35, 22, 14, mx, my)) sendButton(FilterContainer.LESS);
        if (isMouseInLocalRect(146, 35, 22, 14, mx, my)) sendButton(FilterContainer.MORE);
        if (menu.liquid()) {
            if (isMouseInLocalRect(8, 154, 34, 15, mx, my)) page = Math.floorMod(page - 1, PAGES);
            if (isMouseInLocalRect(134, 154, 34, 15, mx, my)) page = (page + 1) % PAGES;
            for (int i = 0; i < ROWS; i++) {
                int id = page * ROWS + i;
                if (id < FLUIDS.length && isMouseInLocalRect(8, 54 + i * 16, 160, 14, mx, my)) sendButton(id);
            }
        } else {
            var slot = getSlotThatMouseIsOver(mx, my);
            if (slot != null && slot.getHasStack()) sendButton(slot.slotNumber);
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1 || key == mc.gameSettings.keyBindInventory.keyCode) mc.thePlayer.closeScreen();
    }
}
