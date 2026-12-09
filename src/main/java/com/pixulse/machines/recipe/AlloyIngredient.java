package com.pixulse.machines.recipe;

import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.Objects;

public record AlloyIngredient(Item item, int subtype, int count) {
    public AlloyIngredient {
        Objects.requireNonNull(item, "item");
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive: " + count);
        }
    }

    public AlloyIngredient(Item item, int count) {
        this(item, -1, count);
    }

    public boolean matchesItem(ItemStack stack) {
        return stack != null && stack.getItem() == item && (subtype < 0 || stack.getItemSubtype() == subtype);
    }

    public boolean matches(ItemStack stack) {
        return matchesItem(stack) && stack.stackSize >= count;
    }
}
