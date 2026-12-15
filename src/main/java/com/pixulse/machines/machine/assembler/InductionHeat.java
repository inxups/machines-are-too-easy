package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AssemblerRecipe;
import net.minecraft.NBTTagCompound;

/** Four heat units per powered tick, one lost per idle tick. Progress uses quarter ticks. */
public final class InductionHeat {
    private static final int PER_PERCENT = 80;
    private static final int MAX = 100 * PER_PERCENT;
    private int units;
    private int minimum;
    private MATEFluid melt;

    public int percent() { return units / PER_PERCENT; }
    public int minimum() { return minimum; }
    public MATEFluid melt() { return melt; }
    public static int speedPercent(int heat) { return 50 + 25 * (heat / 25); }

    void select(AssemblerRecipe.Induction charge) {
        minimum = charge == null ? 0 : charge.minimumHeat();
        melt = charge == null ? null : charge.melt();
    }

    int advance() {
        int heat = percent();
        units = Math.min(MAX, units + 4);
        return heat < minimum ? 0 : speedPercent(heat) / 25;
    }

    boolean cool() {
        if (units == 0) return false;
        units--;
        return true;
    }

    void save(NBTTagCompound tag) {
        tag.setInteger("InductionHeat", units);
    }

    void load(NBTTagCompound tag) {
        units = Math.max(0, Math.min(MAX, tag.getInteger("InductionHeat")));
    }

    void writeVisual(NBTTagCompound tag) {
        save(tag);
        if (melt != null) tag.setString("InductionMelt", melt.id());
    }

    void readVisual(NBTTagCompound tag) {
        load(tag);
        melt = MATEFluid.byId(tag.getString("InductionMelt"));
    }
}
