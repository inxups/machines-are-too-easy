package com.pixulse.machines.machine.gravitic;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AlloyIngredient;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class GraviticRecipeRegistry {
    private static final List<GraviticRecipe> RECIPES = new ArrayList<>();

    private GraviticRecipeRegistry() {
    }

    public record MatchResult(GraviticRecipe recipe, int[] consumeCounts) {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void register(GraviticRecipe recipe) {
        RECIPES.add(Objects.requireNonNull(recipe, "recipe"));
    }

    public static List<GraviticRecipe> recipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static GraviticRecipe findById(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (GraviticRecipe recipe : RECIPES) {
            if (recipe.id().equals(id)) {
                return recipe;
            }
        }
        return null;
    }

    public static boolean isKnownIngredient(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        for (GraviticRecipe recipe : RECIPES) {
            for (AlloyIngredient ingredient : recipe.inputs()) {
                if (ingredient.matchesItem(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static MatchResult findMatch(List<ItemStack> inputSlots, MATEFluid fluid, int fluidAmount, int availableTier,
                                        double fluidMultiplier) {
        if (inputSlots == null || inputSlots.isEmpty()) {
            return null;
        }
        for (GraviticRecipe recipe : RECIPES) {
            if (recipe.minTier() > availableTier) {
                continue;
            }
            if (!matchesFluid(recipe, fluid, fluidAmount, fluidMultiplier)) {
                continue;
            }
            int[] consumeCounts = matchIngredients(recipe.inputs(), inputSlots);
            if (consumeCounts != null) {
                return new MatchResult(recipe, consumeCounts);
            }
        }
        return null;
    }

    public static int adjustedFluidAmount(GraviticRecipe recipe, double fluidMultiplier) {
        if (recipe.fluidInput() == null || recipe.fluidAmount() <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(recipe.fluidAmount() * fluidMultiplier));
    }

    private static boolean matchesFluid(GraviticRecipe recipe, MATEFluid fluid, int fluidAmount, double fluidMultiplier) {
        if (recipe.fluidInput() == null) {
            return true;
        }
        return fluid == recipe.fluidInput() && fluidAmount >= adjustedFluidAmount(recipe, fluidMultiplier);
    }

    private static int[] matchIngredients(List<AlloyIngredient> ingredients, List<ItemStack> slots) {
        int[] remaining = new int[slots.size()];
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i);
            remaining[i] = s != null && s.stackSize > 0 ? s.stackSize : 0;
        }
        int[] consume = new int[slots.size()];
        for (AlloyIngredient ingredient : ingredients) {
            int need = ingredient.count();
            for (int i = 0; i < slots.size() && need > 0; i++) {
                if (remaining[i] <= 0 || !ingredient.matchesItem(slots.get(i))) {
                    continue;
                }
                int take = Math.min(need, remaining[i]);
                remaining[i] -= take;
                consume[i] += take;
                need -= take;
            }
            if (need > 0) {
                return null;
            }
        }
        return consume;
    }
}
