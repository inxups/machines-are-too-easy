package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.inxups.inxvscore.client.guide.ItemGuide;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.assembler.StockContainer;
import net.minecraft.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import java.util.List;

public final class StockGui extends CoreContainerGui implements ItemGuide.Hover {
    private final StockContainer menu;
    private static final String[] KEYS = {
            "prev", "next", "back", "forward", "sample", "sort", "lock", "held", "same", "all"};
    private int mode;
    public StockGui(EntityPlayer p, AssemblerTile tile) {
        super(new StockContainer(p, tile), 260, 230);
        menu = (StockContainer) inventorySlots;
    }
    private String tr(String key) {
        return I18n.getString("mate.stock." + key);
    }
    @Override
    protected boolean showInventoryLabel() {
        return false;
    }
    @Override
    protected String getGuiTitle() {
        return I18n.getString("container." + menu.type.key);
    }
    @Override
    protected int getDividerY() {
        return 141;
    }
    @Override
    protected void drawMachineBackground(float partial, int mx, int my) {
        for (int i = 0; i < 10; i++) {
            boolean on = i == 4 && (menu.flags & 2) != 0 || i == 5 && (menu.flags & 4) != 0
                    || i == 6 && (menu.flags & 1) != 0;
            menuButton(6 + i % 5 * 50, 108 + i / 5 * 16, 48, 14, tr(KEYS[i]), on, mx, my);
        }
        for (int i = 0; i < 4; i++) menuButton(176, 149 + 19 * i, 76, 16, tr("mode" + i), mode == i, mx, my);
        for (int i = 0; i < 12; i++) {
            int x = 6 + i % 4 * 62, y = 35 + i / 4 * 24;
            var s = menu.icons[i];
            int n = mode == 1 ? menu.floors[i] : mode == 2 ? menu.ceilings[i] : menu.counts[i];
            menuButton(x, y, 60, 22, "", s != null && mode != 0, mx, my);
            if (s == null)
                continue;
            String label = n >= 1000000 ? n / 1000000 + "." + n / 100000 % 10 + "M"
                    : n >= 10000        ? n / 1000 + "k"
                                        : "" + n;
            guiFont.drawString(label, guiLeft + x + 21, guiTop + y + 7, GuiTheme.TEXT_PRIMARY);
        }
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        itemRenderer.zLevel = 100;
        for (int i = 0; i < 12; i++)
            if (menu.icons[i] != null)
                itemRenderer.renderItemAndEffectIntoGUI(fontRenderer, mc.getTextureManager(), menu.icons[i],
                        guiLeft + 9 + i % 4 * 62, guiTop + 38 + i / 4 * 24);
        itemRenderer.zLevel = 0;
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }
    @Override
    protected void drawMachineForeground(int mx, int my) {
        String cap = menu.capacity == 0 ? tr("offline") : menu.used + "/" + menu.capacity;
        guiFont.drawString(cap, 251 - guiFont.getStringWidth(cap), 7, GuiTheme.TEXT_PRIMARY);
        String pos = menu.length == 0 ? "" : " #" + (menu.index + 1) + "/" + menu.length + "  ";
        guiFont.drawString(fitLabel((menu.current + 1) + "/" + menu.pageCount + "  " + pos + "[" + menu.x + ", "
                                           + menu.y + ", " + menu.z + "]   " + menu.energy + " RE",
                                   242),
                8, 21, GuiTheme.TEXT_MUTED);
    }
    @Override
    public ItemStack guideStack(int x, int y) {
        int index = hover(x, y);
        return index < 0 ? null : menu.icons[index];
    }

    private int hover(int mx, int my) {
        for (int i = 0; i < 12; i++)
            if (isMouseInLocalRect(6 + i % 4 * 62, 35 + i / 4 * 24, 60, 22, mx, my))
                return i;
        return -1;
    }
    @Override
    protected void drawOverlayTooltips(int mx, int my) {
        int i = hover(mx, my);
        if (i >= 0 && menu.icons[i] != null)
            drawHoverTooltip(
                    List.of(menu.icons[i].getDisplayName() + " × " + menu.counts[i],
                            tr("mode1") + " " + menu.floors[i] + "   " + tr("mode2") + " " + menu.ceilings[i],
                            tr("transit") + " " + menu.inTransit[i],
                            tr("flow") + " +" + menu.incoming + " / -" + menu.outgoing, tr("help")),
                    mx, my);
        if (isMouseInLocalRect(6, 19, 246, 14, mx, my))
            drawHoverTooltip(List.of(tr("flow") + " +" + menu.incoming + " / -" + menu.outgoing,
                                     tr("lookup") + " " + menu.matched + "   " + tr("missing") + " " + menu.offline),
                    mx, my);
    }
    @Override
    protected void mouseClicked(int mx, int my, int button) {
        for (int i = 0; i < 10; i++)
            if (isMouseInLocalRect(6 + i % 5 * 50, 108 + i / 5 * 16, 48, 14, mx, my)) {
                menu.request(i);
                return;
            }
        for (int i = 0; i < 4; i++)
            if (isMouseInLocalRect(176, 149 + 19 * i, 76, 16, mx, my)) {
                mode = i;
                return;
            }
        int i = hover(mx, my);
        if (i >= 0) {
            menu.request(10 + i + 12 * (mode == 0 ? (button == 1 ? 1 : 0) : mode + 1));
            return;
        }
        super.mouseClicked(mx, my, button);
    }
}
