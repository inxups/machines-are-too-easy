package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * Recipe definition for the multiblock Assembler.
 */
public record AssemblerRecipe(
        String id,
        List<AlloyIngredient> itemInputs,
        MATEFluid fluidInput,
        int fluidAmount,
        ItemStack output,
        int durationTicks,
        int energyPerTick
) {
    public static final int MAX_ITEM_INPUTS = 4;

    public AssemblerRecipe {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        Objects.requireNonNull(itemInputs, "itemInputs");
        if (itemInputs.size() > MAX_ITEM_INPUTS) {
            throw new IllegalArgumentException("itemInputs cannot exceed " + MAX_ITEM_INPUTS + ": " + itemInputs.size());
        }
        if (fluidAmount < 0) {
            throw new IllegalArgumentException("fluidAmount must be non-negative: " + fluidAmount);
        }
        if ((fluidInput == null) != (fluidAmount == 0)) {
            throw new IllegalArgumentException("fluidInput and fluidAmount must both be set or both empty");
        }
        if (itemInputs.isEmpty() && fluidInput == null) {
            throw new IllegalArgumentException("AssemblerRecipe requires at least one item or fluid input");
        }
        Objects.requireNonNull(output, "output");
        if (output.stackSize <= 0) {
            throw new IllegalArgumentException("output stackSize must be positive");
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be positive: " + durationTicks);
        }
        if (energyPerTick < 0) {
            throw new IllegalArgumentException("energyPerTick must be non-negative: " + energyPerTick);
        }
        itemInputs = List.copyOf(itemInputs);
        output = output.copy();
    }

    public ItemStack outputCopy() {
        return output.copy();
    }

    public int totalEnergy() {
        return durationTicks * energyPerTick;
    }
}
