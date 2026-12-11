package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.register.MATEItems;
import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.function.Supplier;

public record RefineryRecipe(String id, MATEFluid input, int inputAmount, Supplier<Item> outputSupplier,
                             int outputCount, int durationTicks, int energyPerTick) {
    public static final RefineryRecipe OIL_TO_RAW_PLASTIC =
            new RefineryRecipe("raw_plastic", MATEFluid.OIL, 1_000, () -> MATEItems.rawPlastic, 2, 200, 16);

    public Item outputItem() {
        return outputSupplier.get();
    }

    public ItemStack output() {
        return new ItemStack(outputItem(), outputCount);
    }
}
