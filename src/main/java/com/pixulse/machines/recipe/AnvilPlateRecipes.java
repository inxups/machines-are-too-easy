package com.pixulse.machines.recipe;

import net.minecraft.Item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnvilPlateRecipes {
    private static final Map<Item, Recipe> BY_INGOT = new LinkedHashMap<>();

    private AnvilPlateRecipes() {
    }

    public static void clear() {
        BY_INGOT.clear();
    }

    public static void register(String id, Item ingot, Item plate) {
        BY_INGOT.put(ingot, new Recipe(id, ingot, plate));
    }

    public static Recipe find(Item ingot) {
        return BY_INGOT.get(ingot);
    }

    public static List<Recipe> recipes() {
        return List.copyOf(BY_INGOT.values());
    }

    public record Recipe(String id, Item ingot, Item plate) {
    }
}
