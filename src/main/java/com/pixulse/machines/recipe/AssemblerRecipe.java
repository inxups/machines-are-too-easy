package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.Block;
import net.minecraft.ItemStack;

import java.util.List;
import java.util.Objects;

/** Controller input plus optional feed tank. Product list order is the physical port order. */
public record AssemblerRecipe(
        String id, List<AlloyIngredient> itemInputs, MATEFluid fluidInput, int fluidAmount,
        Volume secondary, List<ItemStack> products, List<Volume> fluids,
        int durationTicks, int energyPerTick, int generatedEnergy, Block sourceBelow,
        Induction induction, Conditions conditions
) {
    /** Pressure in absolute Pa. A zero target leaves that axis uncontrolled. */
    public record Conditions(int kelvin, int pascal, int volts) {
        public static final Conditions NONE = new Conditions(0, 0, 0);

        public Conditions {
            if (kelvin < 0 || kelvin > 3000 || pascal < 0 || pascal > 15_000_000
                    || volts != 0 && volts != 512 && volts != 2048) throw new IllegalArgumentException();
        }

        public boolean active() { return kelvin != 0 || pascal != 0 || volts != 0; }

        public int temperatureStep() {
            if (kelvin < 300) return 2;
            if (kelvin <= 1100) return 4;
            return kelvin <= 1800 ? 8 : 12;
        }

        public int pressureStep() {
            if (pascal < 100_000) return 250;
            return pascal <= 800_000 ? 5000 : 25000;
        }

        public static final int STARTUP_RE_PER_TICK = 64;

        public int startupTicks() { return ticksFrom(300 * 4, 100_000); }

        public int ticksFrom(int quarterKelvin, int pressure) {
            int thermalGap = kelvin == 0 ? 0 : Math.max(0, kelvin < 300
                    ? quarterKelvin - kelvin * 4 : kelvin * 4 - quarterKelvin);
            int pressureGap = pascal == 0 ? 0 : Math.abs(pascal - pressure);
            return (thermalGap + temperatureStep() - 1) / temperatureStep()
                    + (pressureGap + pressureStep() - 1) / pressureStep();
        }
    }

    public record Induction(MATEFluid melt, int minimumHeat) {
        public Induction {
            Objects.requireNonNull(melt);
            if (minimumHeat < 0 || minimumHeat > 100) throw new IllegalArgumentException("Invalid furnace heat");
        }
    }

    public AssemblerRecipe(String id, List<AlloyIngredient> items, MATEFluid fluid, int amount,
                           Volume secondary, List<ItemStack> products, List<Volume> fluids,
                           int ticks, int rate, int generated, Block source) {
        this(id, items, fluid, amount, secondary, products, fluids, ticks, rate, generated, source, null, Conditions.NONE);
    }

    public static final int MAX_ITEM_INPUTS = 9;

    public record Volume(MATEFluid fluid, int amount) {
        public Volume {
            Objects.requireNonNull(fluid);
            if (amount <= 0 || amount > 16000) throw new IllegalArgumentException("Invalid volume");
        }
    }

    public AssemblerRecipe(String id, List<AlloyIngredient> items, MATEFluid fluid, int amount,
                           ItemStack output, int ticks, int rate) {
        this(id, items, fluid, amount, null, List.of(output), List.of(), ticks, rate, 0, null);
    }

    public AssemblerRecipe {
        if (id == null || id.isBlank() || itemInputs.size() > MAX_ITEM_INPUTS
                || fluidAmount < 0 || fluidAmount > 4000 || (fluidInput == null) != (fluidAmount == 0)
                || products.size() > 3 || fluids.size() > 5
                || products.isEmpty() && fluids.isEmpty() && generatedEnergy == 0 && !(fluidInput != null && id.equals("flare_" + fluidInput.id()))
                || durationTicks < 1 || energyPerTick < 0 || energyPerTick > (conditions.volts() == 2048 ? 1024 : conditions.active() ? 512 : 128)
                || generatedEnergy < 0 || generatedEnergy > 128000
                || generatedEnergy > 0 && energyPerTick != 0
                || itemInputs.isEmpty() && fluidInput == null && secondary == null && sourceBelow == null
                   && (energyPerTick == 0 || generatedEnergy > 0)) {
            throw new IllegalArgumentException("Invalid process " + id);
        }
        for (var stack : products) {
            if (stack.stackSize < 1 || stack.stackSize > stack.getMaxStackSize()) {
                throw new IllegalArgumentException("Invalid stack size in " + id);
            }
        }
        itemInputs = List.copyOf(itemInputs);
        products = products.stream().map(ItemStack::copy).toList();
        fluids = List.copyOf(fluids);
    }

    /** Compatibility with single-product assembler consumers. */
    public ItemStack output() {
        return products.isEmpty() ? null : products.get(0);
    }

    public ItemStack outputCopy() {
        return products.isEmpty() ? null : products.get(0).copy();
    }

    public int totalEnergy() {
        return durationTicks * energyPerTick;
    }
}
