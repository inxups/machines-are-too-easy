package com.pixulse.machines.client.gui;

import com.pixulse.machines.client.MateDisplay;
import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.*;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class GuidePage {
    private static final int WIDTH = 286, HEIGHT = 202, VISIBLE = 10;
    private static final int ACCENT = 0x75D5BF;
    private static final RenderItem ICON = new RenderItem();
    private final MateGuiFont font = new MateGuiFont();
    private final ItemStack icon;
    private final List<Line> lines = new ArrayList<>();
    private final String title, label, footer;
    private int offset;

    private record Line(String text, int color) {}

    GuidePage(ItemStack stack) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight).getScaleFactor();
        font.init(mc.fontRenderer, MateDisplay.pixels(scale));
        icon = stack.copy();
        icon.stackSize = 1;
        title = stack.getDisplayName();
        footer = tr("close");
        var entry = GuideIndex.INSTANCE.entry(stack.getItem());
        String key = stack.getItem().getUnlocalizedName();
        key = key.substring(Math.max(key.lastIndexOf('.'), key.lastIndexOf(':')) + 1);
        String purpose = tr("use." + key);
        if (purpose.startsWith("mate.guide.")) {
            String type = key.substring(key.lastIndexOf('_') + 1);
            purpose = tr("type." + type);
            if (purpose.startsWith("mate.guide.")) {
                if (!entry.structures.isEmpty()) purpose = tr("structural");
                else purpose = null;
            }
        }
        label = tr("title");
        if (purpose != null) section(tr("purpose"), purpose);
        if (entry.layout != null) {
            var rows = entry.layout.layers();
            String size = rows.get(0).get(0).length() + " × " + rows.get(0).size() + " × " + rows.size();
            if (!size.equals("1 × 1 × 1")) section(tr("size"), size + "   " + tr("axes"));
        }
        var machine = entry.machine;
        if (machine != null && machine.recipes.stream().anyMatch(recipe -> recipe.energyPerTick() > 0)) {
            section(tr("supply"), machine.supplyVoltage() + " V" + (machine.waterCooled() ? "   " + tr("cool") : ""));
        }
        names(purpose == null ? "purposeProducts" : "uses", entry.products, entry.fluids, false);
        names("parts", entry.structures, Set.of(), false);
        names("sources", entry.sources, Set.of(), entry.crafting);
        names("makes", entry.makes, entry.yields, false);
    }

    private static String tr(String key) { return I18n.getString("mate.guide." + key); }

    private static String itemName(Item item) {
        String name = new ItemStack(item, 1).getDisplayName();
        if (!name.endsWith(".name")) return name;
        // MITE's optional language pack may be absent.
        String fallback = tr("fallback." + name.substring(0, name.length() - 5));
        return fallback.startsWith("mate.guide.") ? name : fallback;
    }

    private void names(String key, Set<Item> items, Set<MATEFluid> fluids, boolean crafting) {
        if (!crafting && items.isEmpty() && fluids.isEmpty()) return;
        List<String> names = new ArrayList<>();
        if (crafting) names.add(tr("craft"));
        for (Item item : items) {
            names.add(item == Item.getItem(Block.anvil)
                    ? I18n.getString("emi.category.machines_are_too_easy.falling_anvil")
                    : itemName(item));
        }
        for (MATEFluid fluid : fluids) names.add(I18n.getString(fluid.translationKey()));
        lines.add(new Line(tr(key), ACCENT));
        String row = "";
        for (String name : names) {
            String next = row.isEmpty() ? name : row + "  /  " + name;
            if (!row.isEmpty() && font.getStringWidth(next) > WIDTH - 36) {
                wrap(row);
                row = name;
            } else row = next;
        }
        wrap(row);
    }

    private void section(String heading, String body) {
        lines.add(new Line(heading, ACCENT));
        wrap(body);
    }

    private void wrap(String body) {
        while (!body.isEmpty()) {
            int end = 1;
            while (end < body.length() && font.getStringWidth(body.substring(0, end + 1)) <= WIDTH - 36) end++;
            if (end < body.length() && body.charAt(end) < 128) {
                int space = body.lastIndexOf(' ', end);
                if (space > end / 2) end = space;
            }
            lines.add(new Line(body.substring(0, end).trim(), MateGuiTheme.TEXT_PRIMARY));
            body = body.substring(end).stripLeading();
        }
    }

    void close() { font.close(); }

    void scroll(int delta) {
        offset = Math.max(0, Math.min(lines.size() - VISIBLE, offset + delta));
    }

    void draw(Minecraft mc, GuiScreen screen) {
        int x = (screen.width - WIDTH) / 2, y = (screen.height - HEIGHT) / 2;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            MateGuiRenderer.drawRoundedRect(0, 0, screen.width, screen.height, 0, 0xAD090B0E);
            MateGuiRenderer.drawRoundedRect(x, y, WIDTH, HEIGHT, 6, 0xFF17191D);
            MateGuiRenderer.drawRoundedRectOutline(x, y, WIDTH, HEIGHT, 6, 1, 0xFF45494D);
            MateGuiRenderer.drawRoundedRect(x + 12, y + 9, 26, 26, 4, 0xFF303538);
            font.drawString(label, x + 47, y + 10, MateGuiTheme.TEXT_MUTED);
            String name = title;
            while (font.getStringWidth(name) > WIDTH - 68 && !name.isEmpty()) name = name.substring(0, name.length() - 1);
            font.drawString(name.length() == title.length() ? name : name + "...", x + 47, y + 23, MateGuiTheme.TEXT_BRIGHT);
            MateGuiRenderer.drawDivider(mc, x + 14, y + 42, WIDTH - 28);
            for (int i = 0; i < VISIBLE && offset + i < lines.size(); i++) {
                Line line = lines.get(offset + i);
                font.drawString(line.text, x + 14, y + 51 + i * 13, line.color);
            }
            if (lines.size() > VISIBLE) {
                int height = 126 * VISIBLE / lines.size();
                int top = offset * (126 - height) / (lines.size() - VISIBLE);
                MateGuiRenderer.drawRoundedRect(x + WIDTH - 10, y + 51, 2, 126, 1, 0xFF363B40);
                MateGuiRenderer.drawRoundedRect(x + WIDTH - 10, y + 51 + top, 2, height, 1, 0xFF75D5BF);
            }
            MateGuiRenderer.drawDivider(mc, x + 14, y + 181, WIDTH - 28);
            font.drawString(footer, x + 14, y + 187, MateGuiTheme.TEXT_MUTED);
            GL11.glColor4f(1, 1, 1, 1);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            ICON.zLevel = 400;
            ICON.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), icon, x + 17, y + 14);
            RenderHelper.disableStandardItemLighting();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
