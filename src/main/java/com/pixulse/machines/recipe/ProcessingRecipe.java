package com.pixulse.machines.recipe;

import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.Objects;

public record ProcessingRecipe(String id, Item inputItem, int inputSubtype, int inputCount,
                               ItemStack output, int durationTicks) {
    public ProcessingRecipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(inputItem, "inputItem");
        Objects.requireNonNull(output, "output");
        if (inputCount <= 0) {
            throw new IllegalArgumentException("inputCount must be positive: " + inputCount);
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be positive: " + durationTicks);
        }
        output = output.copy();
    }

    public boolean matchesInputItem(ItemStack stack) {
        return stack != null
                && stack.itemID == inputItem.itemID
                && (inputSubtype < 0 || stack.getItemSubtype() == inputSubtype);
    }

    public boolean matchesInput(ItemStack stack) {
        return matchesInputItem(stack) && stack.stackSize >= inputCount;
    }

    public ItemStack outputCopy() {
        return output.copy();
    }
}
