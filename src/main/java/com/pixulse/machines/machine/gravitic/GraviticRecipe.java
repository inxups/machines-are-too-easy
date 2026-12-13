package com.pixulse.machines.machine.gravitic;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AlloyIngredient;
import net.minecraft.ItemStack;

import java.util.List;
import java.util.Objects;

public record GraviticRecipe(
        String id,
        List<AlloyIngredient> inputs,
        MATEFluid fluidInput,
        int fluidAmount,
        List<ItemStack> outputs,
        int minTier,
        int totalEnergy
) {
    public static final int MAX_INPUTS = 4;
    public static final int MAX_OUTPUTS = 2;

    public GraviticRecipe {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        Objects.requireNonNull(inputs, "inputs");
        if (inputs.isEmpty() || inputs.size() > MAX_INPUTS) {
            throw new IllegalArgumentException("inputs size out of range: " + inputs.size());
        }
        if (fluidAmount < 0) {
            throw new IllegalArgumentException("fluidAmount must be non-negative: " + fluidAmount);
        }
        if ((fluidInput == null) != (fluidAmount == 0)) {
            throw new IllegalArgumentException("fluidInput and fluidAmount must both be set or both empty");
        }
        Objects.requireNonNull(outputs, "outputs");
        if (outputs.isEmpty() || outputs.size() > MAX_OUTPUTS) {
            throw new IllegalArgumentException("outputs size out of range: " + outputs.size());
        }
        if (minTier < GraviticTier.TIER_1 || minTier > GraviticTier.TIER_3) {
            throw new IllegalArgumentException("minTier must be 1..3: " + minTier);
        }
        if (totalEnergy <= 0) {
            throw new IllegalArgumentException("totalEnergy must be positive: " + totalEnergy);
        }
        inputs = List.copyOf(inputs);
        outputs = outputs.stream().map(ItemStack::copy).toList();
    }

    public List<ItemStack> outputCopies() {
        return outputs.stream().map(ItemStack::copy).toList();
    }
}
