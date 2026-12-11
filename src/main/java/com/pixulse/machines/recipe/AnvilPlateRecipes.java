package com.pixulse.machines.recipe;

import net.minecraft.Item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class AnvilPlateRecipes {
    public static final float PLATE_CHANCE = 0.5F;
    private static final Map<Item, Recipe> BY_INGOT = new LinkedHashMap<>();

    private AnvilPlateRecipes() {
    }

    public static void clear() {
        BY_INGOT.clear();
    }

    public static void register(String id, Item ingot, Item plate) {
        register(id, ingot, plate, 1.0F);
    }

    public static void register(String id, Item ingot, Item plate, float chance) {
        BY_INGOT.put(ingot, new Recipe(id, ingot, plate, chance));
    }

    public static Recipe find(Item ingot) {
        return BY_INGOT.get(ingot);
    }

    public static List<Recipe> recipes() {
        return List.copyOf(BY_INGOT.values());
    }

    public record Recipe(String id, Item ingot, Item plate, float chance) {
        public Recipe {
            if (Float.isNaN(chance) || chance < 0.0F || chance > 1.0F) {
                throw new IllegalArgumentException("Anvil recipe chance must be in [0, 1]: " + chance);
            }
        }

        public int rollOutputCount(int inputCount, Random random) {
            if (inputCount <= 0 || chance <= 0.0F) {
                return 0;
            }
            if (chance >= 1.0F) {
                return inputCount;
            }
            int produced = 0;
            for (int i = 0; i < inputCount; i++) {
                if (random.nextFloat() < chance) {
                    produced++;
                }
            }
            return produced;
        }
    }
}
