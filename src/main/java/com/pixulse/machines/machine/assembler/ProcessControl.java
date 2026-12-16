package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipe.Conditions;
import com.pixulse.machines.register.IndustrialMachine;
import net.minecraft.NBTTagCompound;

import java.util.List;

/** Machine-local conditions. Pipe fluids carry neither temperature nor pressure. */
public final class ProcessControl {
    private static final int ROOM = 300 * 4;
    private static final int AIR = 100_000;
    private int quarters = ROOM;
    private int pressure = AIR;
    private int setting;
    private final IndustrialMachine machine;
    private final List<String> choices;
    private final boolean vents;
    private List<AssemblerRecipe> selected;
    Conditions target = Conditions.NONE;
    int blockedPort;

    ProcessControl(IndustrialMachine machine) {
        this.machine = machine;
        vents = machine == IndustrialMachine.ADSORBER || machine == IndustrialMachine.AIR_COLUMN;
        choices = switch (machine) {
            case TUBE_FURNACE -> List.of("crack", "deep", "reform");
            case SYNTHESIS_TOWER -> List.of("shift", "methanol");
            case REACTOR -> List.of("leach", "urea_resin", "cooling", "additive", "industrial_oil");
            case CENTRIFUGE -> List.of("titanium");
            case STAMPING_PRESS -> List.of("board");
            case COIL_WINDER -> List.of("precision");
            default -> List.of();
        };
        select(0);
    }

    private void select(int value) {
        setting = Math.max(0, Math.min(value, vents ? 2 : choices.size()));
        selected = setting == 0 || vents ? machine.recipes : machine.recipes.stream()
                .filter(r -> r.id().equals(choices.get(setting - 1))).toList();
    }

    List<AssemblerRecipe> recipes() { return selected; }
    boolean adjustable() { return vents || !choices.isEmpty(); }
    int setting() { return setting; }
    public String label(int index) {
        if (vents) return "mate.vent." + index;
        return "mate.mode." + (index == 0 || index > choices.size() ? "auto" : choices.get(index - 1));
    }

    void resetRecipeMode() {
        if (!vents) select(0);
    }

    boolean ventControl() { return vents; }

    String cycle() {
        select((setting + 1) % (vents ? 3 : choices.size() + 1));
        return label(setting);
    }

    boolean canVent(int port, AssemblerRecipe recipe) {
        return vents && setting == port && recipe.id().equals("air");
    }

    int temperature() { return quarters / 4; }
    int pressureReading() { return pressure < 1000 ? -pressure : pressure / 1000; }
    int startupSeconds() { return (target.ticksFrom(quarters, pressure) + 19) / 20; }

    private boolean thermal() {
        if (target.kelvin() == 0) return false;
        int goal = target.kelvin() * 4;
        return goal < ROOM ? quarters > goal : quarters < goal;
    }

    boolean starting() {
        return thermal() || target.pascal() != 0 && pressure != target.pascal();
    }

    private static int move(int value, int goal, int step) {
        return value + Math.max(-step, Math.min(step, goal - value));
    }

    boolean acceptsCoolant() {
        return machine == IndustrialMachine.COLD_BOX || machine == IndustrialMachine.AIR_COLUMN;
    }

    boolean advance(FluidTank secondary) {
        boolean precooled = false;
        // A charge is spent only after the output and startup power checks.
        if (acceptsCoolant() && quarters > 200 * 4 && secondary != null
                && secondary.drain(MATEFluid.LIQUID_NITROGEN, 250, true) == 250) {
            secondary.drain(MATEFluid.LIQUID_NITROGEN, 250, false);
            quarters = 120 * 4;
            precooled = true;
        }
        if (thermal()) quarters = move(quarters, target.kelvin() * 4, target.temperatureStep());
        else pressure = move(pressure, target.pascal(), target.pressureStep());
        return precooled;
    }

    boolean idle() {
        if (quarters == ROOM && pressure == AIR) return false;
        quarters = move(quarters, ROOM, 1);
        pressure = move(pressure, AIR, pressure > 800_000 ? 12500 : pressure < AIR ? 125 : 2500);
        return true;
    }

    void save(NBTTagCompound tag) {
        tag.setInteger("ThermalOffset", quarters - ROOM);
        tag.setInteger("PressureOffset", pressure - AIR);
        tag.setString("ProcessSetting", label(setting));
    }

    void load(NBTTagCompound tag) {
        quarters = Math.max(0, Math.min(12000, ROOM + tag.getInteger("ThermalOffset")));
        pressure = Math.max(100, Math.min(15_000_000, AIR + tag.getInteger("PressureOffset")));
        for (int i = 0; i <= (vents ? 2 : choices.size()); i++) {
            if (label(i).equals(tag.getString("ProcessSetting"))) select(i);
        }
    }
}
