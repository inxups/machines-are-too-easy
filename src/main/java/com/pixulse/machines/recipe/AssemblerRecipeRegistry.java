package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Registry and slot-matching helper for {@link AssemblerRecipe}.
 */
public final class AssemblerRecipeRegistry {
    private static final List<AssemblerRecipe> RECIPES = new ArrayList<>();

    private AssemblerRecipeRegistry() {
    }

    public record MatchResult(AssemblerRecipe recipe, int[] consumeCounts) {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void register(AssemblerRecipe recipe) {
        Objects.requireNonNull(recipe);
        // Prefer a complete assembly to a subcomponent of that assembly.
        int index = 0;
        while (index < RECIPES.size() && RECIPES.get(index).itemInputs().size() >= recipe.itemInputs().size()) index++;
        RECIPES.add(index, recipe);
    }

    public static List<AssemblerRecipe> recipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static boolean isKnownIngredient(ItemStack stack) {
        return isKnownIngredient(RECIPES, stack);
    }

    public static boolean isKnownIngredient(List<AssemblerRecipe> recipes, ItemStack stack) {
        if (stack == null) {
            return false;
        }
        for (AssemblerRecipe recipe : recipes) {
            for (AlloyIngredient ingredient : recipe.itemInputs()) {
                if (ingredient.matchesItem(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static MatchResult findMatch(ItemStack[] inputSlots, MATEFluid fluid, int fluidAmount) {
        return findMatch(RECIPES, inputSlots, fluid, fluidAmount);
    }

    public static MatchResult findMatch(List<AssemblerRecipe> recipes, ItemStack[] inputSlots,
                                        MATEFluid fluid, int fluidAmount) {
        return findMatch(recipes, inputSlots, fluid, fluidAmount, null, 0);
    }

    public static MatchResult findMatch(List<AssemblerRecipe> recipes, ItemStack[] inputSlots,
                                        MATEFluid fluid, int fluidAmount, MATEFluid second, int secondAmount) {
        if (inputSlots == null || inputSlots.length == 0) {
            return null;
        }
        int occupied = 0;
        for (var stack : inputSlots) if (stack != null && stack.stackSize > 0) occupied++;
        for (AssemblerRecipe recipe : recipes) {
            // Do not consume a two-metal subset of a three-metal induction charge.
            if (recipe.induction() != null && occupied != recipe.itemInputs().size()) continue;
            var feed = recipe.secondary();
            if (feed != null && (feed.fluid() != second || feed.amount() > secondAmount)) continue;
            if (!matchesFluid(recipe, fluid, fluidAmount)) {
                continue;
            }
            // Wait for the full casting volume when a mold is present.
            if (recipe.itemInputs().size() > occupied || (recipe.itemInputs().isEmpty() && occupied > 0)) {
                continue;
            }
            int[] consumeCounts = new int[inputSlots.length];
            boolean[] used = new boolean[inputSlots.length];
            if (matchIngredients(recipe.itemInputs(), 0, inputSlots, used, consumeCounts)) {
                return new MatchResult(recipe, consumeCounts);
            }
        }
        return null;
    }

    private static boolean matchesFluid(AssemblerRecipe recipe, MATEFluid fluid, int fluidAmount) {
        if (recipe.fluidInput() == null) {
            return true;
        }
        return fluid == recipe.fluidInput() && fluidAmount >= recipe.fluidAmount();
    }

    private static boolean matchIngredients(List<AlloyIngredient> ingredients, int index, ItemStack[] slots,
                                            boolean[] used, int[] consumeCounts) {
        if (index == ingredients.size()) {
            return true;
        }
        AlloyIngredient ingredient = ingredients.get(index);
        for (int slot = 0; slot < slots.length; slot++) {
            if (used[slot] || !ingredient.matches(slots[slot])) {
                continue;
            }
            used[slot] = true;
            consumeCounts[slot] = ingredient.count();
            if (matchIngredients(ingredients, index + 1, slots, used, consumeCounts)) {
                return true;
            }
            used[slot] = false;
            consumeCounts[slot] = 0;
        }
        return false;
    }
}
