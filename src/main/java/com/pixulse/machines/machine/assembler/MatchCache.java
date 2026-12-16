package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import net.minecraft.ItemStack;

import java.util.List;

/** A one-entry cache, including misses. Never retains mutable inventory stacks. */
final class MatchCache {
    private final int[] ids, subtypes, counts;
    private final ItemStack[] inputs;
    private List<AssemblerRecipe> programs;
    private MATEFluid fluid, secondary;
    private int amount, secondAmount;
    private AssemblerRecipeRegistry.MatchResult match;

    MatchCache(int slots) {
        ids = new int[slots];
        subtypes = new int[slots];
        counts = new int[slots];
        inputs = new ItemStack[slots];
    }

    AssemblerRecipeRegistry.MatchResult find(List<AssemblerRecipe> recipes, ItemStack[] items,
                                             FluidTank primary, FluidTank second) {
        MATEFluid next = second == null ? null : second.getFluid();
        int volume = second == null ? 0 : second.getAmount();
        boolean changed = programs != recipes || fluid != primary.getFluid() || amount != primary.getAmount()
                || secondary != next || secondAmount != volume;
        for (int i = 0; i < inputs.length; i++) {
            var stack = items[i];
            int id = stack == null ? -1 : stack.itemID;
            int subtype = stack == null ? 0 : stack.getItemSubtype();
            int count = stack == null ? 0 : stack.stackSize;
            if (ids[i] == id && subtypes[i] == subtype && counts[i] == count) continue;
            ids[i] = id;
            subtypes[i] = subtype;
            counts[i] = count;
            changed = true;
        }
        if (changed) {
            programs = recipes;
            fluid = primary.getFluid();
            amount = primary.getAmount();
            secondary = next;
            secondAmount = volume;
            System.arraycopy(items, 0, inputs, 0, inputs.length);
            match = AssemblerRecipeRegistry.findMatch(recipes, inputs, fluid, amount, secondary, secondAmount);
            java.util.Arrays.fill(inputs, null);
        }
        return match;
    }
}
