package com.pixulse.machines.recipe;

import net.minecraft.ItemStack;

import java.util.List;
import java.util.Objects;

public record AlloyRecipe(List<AlloyIngredient> inputs, ItemStack output, int tier, int minHeatLevel, int durationTicks) {
    public AlloyRecipe {
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(output, "output");
        if (inputs.isEmpty()) {
            throw new IllegalArgumentException("inputs must not be empty");
        }
        if (tier <= 0) {
            throw new IllegalArgumentException("tier must be positive: " + tier);
        }
        if (minHeatLevel < 0) {
            throw new IllegalArgumentException("minHeatLevel must not be negative: " + minHeatLevel);
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be positive: " + durationTicks);
        }
        inputs = List.copyOf(inputs);
        output = output.copy();
    }

    /** Stable across registry reordering and changes to numeric item IDs. */
    public String progressKey() {
        StringBuilder key = new StringBuilder(output.getItem().getUnlocalizedName())
                .append('/').append(output.getItemSubtype()).append('/').append(output.stackSize)
                .append('/').append(durationTicks).append('/').append(minHeatLevel);
        for (var input : inputs) {
            key.append('|').append(input.item().getUnlocalizedName())
                    .append('/').append(input.subtype()).append('/').append(input.count());
        }
        return key.toString();
    }

    public ItemStack outputCopy() {
        return output.copy();
    }
}
