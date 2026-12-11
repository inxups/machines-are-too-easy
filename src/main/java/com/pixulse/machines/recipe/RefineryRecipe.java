package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.ItemStack;

import java.util.Objects;

/**
 * Recipe definition for the multiblock Refinery supporting item and/or fluid outputs.
 */
public record RefineryRecipe(
        String id,
        MATEFluid inputFluid,
        int inputAmount,
        ItemStack outputItem,
        MATEFluid outputFluid,
        int outputFluidAmount,
        int durationTicks,
        int energyPerTick
) {
    public RefineryRecipe {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        Objects.requireNonNull(inputFluid, "inputFluid");
        if (inputAmount <= 0) {
            throw new IllegalArgumentException("inputAmount must be positive: " + inputAmount);
        }
        if (outputItem != null && outputItem.stackSize <= 0) {
            throw new IllegalArgumentException("outputItem stackSize must be positive");
        }
        if (outputFluidAmount < 0) {
            throw new IllegalArgumentException("outputFluidAmount must be non-negative: " + outputFluidAmount);
        }
        if ((outputFluid == null) != (outputFluidAmount == 0)) {
            throw new IllegalArgumentException("outputFluid and outputFluidAmount must both be set or both empty");
        }
        if (outputItem == null && outputFluid == null) {
            throw new IllegalArgumentException("RefineryRecipe requires at least one item or fluid output");
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be positive: " + durationTicks);
        }
        if (energyPerTick < 0) {
            throw new IllegalArgumentException("energyPerTick must be non-negative: " + energyPerTick);
        }
        outputItem = outputItem == null ? null : outputItem.copy();
    }

    public boolean hasItemOutput() {
        return outputItem != null;
    }

    public boolean hasFluidOutput() {
        return outputFluid != null && outputFluidAmount > 0;
    }

    public ItemStack outputItemCopy() {
        return outputItem == null ? null : outputItem.copy();
    }

    public int totalEnergy() {
        return durationTicks * energyPerTick;
    }
}
