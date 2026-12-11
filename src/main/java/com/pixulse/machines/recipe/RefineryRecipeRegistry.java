package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Registry and lookup helper for {@link RefineryRecipe}.
 */
public final class RefineryRecipeRegistry {
    private static final List<RefineryRecipe> RECIPES = new ArrayList<>();

    private RefineryRecipeRegistry() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void register(RefineryRecipe recipe) {
        RECIPES.add(Objects.requireNonNull(recipe, "recipe"));
    }

    public static List<RefineryRecipe> recipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static RefineryRecipe findMatch(MATEFluid fluid, int amount) {
        if (fluid == null || amount <= 0) {
            return null;
        }
        for (RefineryRecipe recipe : RECIPES) {
            if (recipe.inputFluid() == fluid && amount >= recipe.inputAmount()) {
                return recipe;
            }
        }
        return null;
    }

    public static RefineryRecipe findById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        for (RefineryRecipe recipe : RECIPES) {
            if (recipe.id().equals(id)) {
                return recipe;
            }
        }
        return null;
    }
}
