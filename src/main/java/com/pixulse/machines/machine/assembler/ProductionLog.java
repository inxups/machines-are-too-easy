package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.recipe.AssemblerRecipe;
import net.minecraft.NBTTagCompound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Successful batches at this controller. A stopped cycle or a recipe change never counts. */
final class ProductionLog {
    private static final String KEY = "RecipeBatches";
    private final Map<String, Integer> counts = new HashMap<>();

    void record(String recipe) {
        counts.merge(recipe, 1, (n, one) -> n == Integer.MAX_VALUE ? n : n + 1);
    }

    boolean matches(String recipe, int minimum) {
        if (minimum < 1) return false;
        int wildcard = recipe.indexOf('*');
        if (wildcard < 0) return counts.getOrDefault(recipe, 0) >= minimum;
        String prefix = recipe.substring(0, wildcard);
        String suffix = recipe.substring(wildcard + 1);
        for (var entry : counts.entrySet()) {
            String id = entry.getKey();
            if (entry.getValue() >= minimum && id.length() >= prefix.length() + suffix.length()
                    && id.startsWith(prefix) && id.endsWith(suffix)) return true;
        }
        return false;
    }

    void save(NBTTagCompound tag) {
        if (counts.isEmpty()) return;
        var data = new NBTTagCompound();
        counts.forEach(data::setInteger);
        tag.setCompoundTag(KEY, data);
    }

    void load(NBTTagCompound tag, List<AssemblerRecipe> recipes) {
        counts.clear();
        if (!tag.hasKey(KEY)) return;
        var data = tag.getCompoundTag(KEY);
        for (var recipe : recipes) {
            int n = data.getInteger(recipe.id());
            if (n > 0) counts.put(recipe.id(), n);
        }
    }
}
