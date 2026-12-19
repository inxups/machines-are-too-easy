package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.energy.PowerContainer;
import com.pixulse.machines.machine.energy.PowerUnit;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.I18n;
import java.util.ArrayList;
import java.util.List;

import static com.pixulse.machines.register.IndustrialMachine.*;

public final class PowerGui extends CoreContainerGui {
    private final PowerContainer menu;
    private final PowerUnit unit;
    private final List<Key> keys = new ArrayList<>();
    private boolean settings;

    private record Key(int x, int y, int width, String text, int action, boolean active) {
        boolean hit(int x, int y) { return x >= this.x && x < this.x + width && y >= this.y && y < this.y + 14; }
    }

    public PowerGui(EntityPlayer player, AssemblerTile tile) {
        super(new PowerContainer(player, tile), 234, 190);
        menu = (PowerContainer)inventorySlots;
        unit = menu.unit;
        settings = unit.storage;
    }

    private static String tr(String id) { return I18n.getString("mate.grid." + id); }
    @Override protected boolean showInventoryLabel() { return false; }
    @Override protected int getDividerY() { return 53; }
    @Override protected String getGuiTitle() { return I18n.getString("container." + unit.type.key); }
    private void key(int x, int y, int w, String text, int id, boolean selected) {
        keys.add(new Key(x, y, w, text, id, selected));
    }

    @Override protected void drawMachineBackground(float partial, int mx, int my) {
        keys.clear();
        if (unit.distribution || unit.storage && unit.type.compact()) {
            key(153, 4, 73, tr(settings ? "ports" : "options"), 100, false);
        }
        if (!settings && (unit.distribution || unit.storage)) {
            for (int i = 0; i < 6; i++) {
                int bits = menu.get(20 + i), y = 76 + i * 18;
                int mode = bits & 3, rank = bits >> 5 & 7;
                String name = bits >> 10 == 0 ? tr("side." + (unit.type.compact() ?
                        EnumFace.values()[i].name() : "line")) : tr("label." + (bits >> 10));
                key(7, y, 65, (i + 1) + " " + name, 10 * i + 4, false);
                key(74, y, 39, tr("mode." + mode), i * 10, mode == 2);
                key(115, y, 32, "" + PowerUnit.LIMITS[bits >> 2 & 7], i * 10 + 1, false);
                if (unit.distribution) key(149, y, 29, "P" + rank, i * 10 + 2, (menu.get(13) == 1 || menu.get(14) < 4) && rank <= menu.get(14));
                key(180, y, 46, tr("gate." + (bits >> 8 & 3)), i * 10 + 3, false);
            }
        } else if (unit.distribution) {
            key(8, 60, 109, tr(menu.get(13) == 1 ? "shed" : "manual"), 60, menu.get(13) == 1);
            key(119, 60, 107, tr("margin") + " +" + menu.get(15) + "%", 69, false);
            for (int i = 0; i < 4; i++) adjust(85 + i * 19, 61 + i * 2);
        } else if (unit.storage) {
            for (int i = 0; i < 3; i++) adjust(65 + i * 22, 70 + i * 2);
        } else if (unit.type == POWER_METER || unit.type == BRAKE_BOX) key(8, 160, 95, tr("reset"), 76, false);
        for (var k : keys) menuButton(k.x, k.y, k.width, 14, k.text, k.active, mx, my);
        float fill = unit.type == BRAKE_BOX ? menu.get(2) / (float) unit.rating : menu.energy() / (float)unit.capacity;
        GuiRenderer.drawProgressBar(mc, guiLeft + 8, guiTop + 35, 218, 4, Math.min(1, fill), GuiTheme.ENERGY_FILL);
    }

    private void adjust(int y, int action) {
        key(142, y, 20, "-", action, false);
        key(206, y, 20, "+", action + 1, false);
    }

    private void line(int x, int y, String text) {
        guiFont.drawString(fitLabel(text, 227 - x), x, y, GuiTheme.TEXT_PRIMARY);
    }

    @Override protected void drawMachineForeground(int mx, int my) {
        int in = menu.get(2), out = menu.get(3);
        if (unit.type.vessel()) {
            line(8, 22, menu.energy() + " / " + unit.capacity + " mB");
            var gas = com.pixulse.machines.fluid.MATEFluid.byOrdinal(in - 1);
            line(8, 65, gas == null ? tr("empty") : I18n.getString(gas.translationKey()));
            line(8, 90, tr(unit.type == FLUID_STATION ? "dockPort" : unit.type == CRYO_TANK ? "coldPort"
                    : unit.type == GAS_HOLDER || unit.type == GAS_SPHERE ? "gasPort" : "liquidPort"));
            return;
        }
        line(8, 22, unit.type == BRAKE_BOX ? tr("dump") + " " + menu.total() + " RE" :
                menu.energy() + " / " + unit.capacity + " RE");
        line(8, 42, tr("flowIn") + " " + in + "    " + tr("flowOut") + " " + out + " RE/t     " + tr("rated") + " " + unit.rating);
        if (!settings && (unit.distribution || unit.storage)) {
            line(9, 60, unit.type == SUBSTATION ? "2048V P" + menu.get(14) : tr("name"));
            line(76, 60, tr("mode"));
            line(117, 60, "RE/t");
            if (unit.distribution) line(151, 60, "P");
            line(182, 60, tr("redstone"));
        } else if (unit.distribution) {
            for (int i = 0; i < 4; i++) {
                line(8, 88 + 19 * i, tr("cut") + " P" + (i + 1));
                line(171, 88 + 19 * i, menu.get(16 + i) + "%");
            }
            line(8, 170, tr("available") + " " + menu.get(26) + "%   " + tr("tier") + " P" + menu.get(14));
        } else if (unit.storage) {
            for (int i = 0; i < 3; i++) {
                line(8, 68 + 22 * i, tr("bound." + i));
                line(171, 68 + 22 * i, menu.get(10 + i) + "%");
            }
            int percent = Math.max(menu.get(11), menu.get(27) == 1 ? 0 : menu.get(12));
            long usable = Math.max(0, menu.energy() - unit.atPercent(percent));
            line(8, 134, tr("eta") + "  " + (out > in ? usable / (20 * (out - in)) + " s" : "--"));
            line(8, 150, tr("reserve." + menu.get(27)));
            line(8, 167, tr(unit.type == STORAGE_ARRAY ? "array" : unit.type == BATTERY_STATION ? "station" : "direction"));
        } else if (unit.type == HYDRO_STATION) {
            line(8, 68, tr("shaft"));
            line(8, 90, tr("hydro"));
            line(8, 112, tr("total") + "  " + menu.total() + " RE");
        } else if (unit.type == STEP_UP) {
            line(8, 68, tr("direction"));
            line(8, 90, tr("step"));
            line(8, 112, tr("stepWire"));
        } else if (unit.type == POWER_METER) {
            line(8, 67, tr("mean") + "  " + menu.get(4) + " RE/t");
            line(8, 87, tr("peak") + "  " + menu.get(5) + " RE/t");
            line(8, 107, tr("total") + "  " + menu.total() + " RE");
            line(8, 127, tr("use") + "  " + out * 100 / unit.rating + "%");
            line(8, 143, tr("direction"));
        } else {
            line(8, 74, tr("heat"));
            line(8, 94, tr("attach"));
            line(8, 114, tr("noReturn"));
        }
    }

    @Override protected void mouseClicked(int x, int y, int button) {
        if (button != 0) return;
        for (var k : keys) if (k.hit(x - guiLeft, y - guiTop)) {
            if (k.action == 100) settings = !settings;
            else sendButton(k.action);
            return;
        }
    }
}
