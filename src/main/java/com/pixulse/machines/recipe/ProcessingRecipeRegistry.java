package com.pixulse.machines.recipe;

import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ProcessingRecipeRegistry {
    private static final List<ProcessingRecipe> RECIPES = new ArrayList<>();

    private ProcessingRecipeRegistry() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void register(ProcessingRecipe recipe) {
        RECIPES.add(Objects.requireNonNull(recipe, "recipe"));
    }

    public static List<ProcessingRecipe> recipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static List<ProcessingRecipe> getMatchingRecipes(ItemStack input) {
        if (input == null) {
            return Collections.emptyList();
        }
        List<ProcessingRecipe> matches = new ArrayList<>();
        for (ProcessingRecipe recipe : RECIPES) {
            if (recipe.matchesInputItem(input)) {
                matches.add(recipe);
            }
        }
        return matches;
    }

    public static boolean isKnownInput(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        for (ProcessingRecipe recipe : RECIPES) {
            if (recipe.matchesInputItem(stack)) {
                return true;
            }
        }
        return false;
    }

    public static int durationTicksForIngot(Item ingot) {
        float difficulty = ingot == null ? 0.0F : ingot.getCraftingDifficultyAsComponent(null);
        if (difficulty <= 0.0F) {
            difficulty = 400.0F;
        }
        double durability = Math.max(1.0D, difficulty / 100.0D);
        return Math.max(20, (int) Math.round(20.0D * (Math.log(durability) / Math.log(2.0D))));
    }
}
