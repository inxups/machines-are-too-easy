package com.pixulse.machines.recipe;

import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AlloyRecipeRegistry {
    private static final List<AlloyRecipe> RECIPES = new ArrayList<>();

    private AlloyRecipeRegistry() {
    }

    public record MatchResult(AlloyRecipe recipe, int[] consumeCounts) {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void register(AlloyRecipe recipe) {
        RECIPES.add(Objects.requireNonNull(recipe, "recipe"));
    }

    public static List<AlloyRecipe> recipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static boolean isKnownIngredient(ItemStack stack, int maxTier) {
        if (stack == null) {
            return false;
        }
        for (AlloyRecipe recipe : RECIPES) {
            if (recipe.tier() > maxTier) {
                continue;
            }
            for (AlloyIngredient ingredient : recipe.inputs()) {
                if (ingredient.matchesItem(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static MatchResult findMatch(ItemStack[] inputSlots, int maxTier) {
        if (inputSlots == null || inputSlots.length == 0) {
            return null;
        }
        for (AlloyRecipe recipe : RECIPES) {
            if (recipe.tier() > maxTier || recipe.inputs().size() > inputSlots.length) {
                continue;
            }
            int[] consumeCounts = new int[inputSlots.length];
            boolean[] used = new boolean[inputSlots.length];
            if (matchIngredients(recipe.inputs(), 0, inputSlots, used, consumeCounts)) {
                return new MatchResult(recipe, consumeCounts);
            }
        }
        return null;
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
