package com.pixulse.machines.machine.foundry;

import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.List;
import com.pixulse.machines.machine.assembler.AssemblerTile;

public final class FoundryTile extends AssemblerTile {
    public static final AssemblerRecipe KINETIC_MITHRIL = new AssemblerRecipe(
            "kinetic_mithril",
            List.of(new AlloyIngredient(Item.ingotMithril, 1), new AlloyIngredient(Item.redstone, 4)),
            MATEFluid.LAVA, FluidBuckets.BUCKET_VOLUME,
            new ItemStack(MATEItems.kineticMithrilIngot), 200, 16);

    public static final List<AssemblerRecipe> RECIPES = new java.util.ArrayList<>();
    private static final int[] NO_SLOTS = {};

    public FoundryTile() {
        super(FoundryStructure.ID, FoundryStructure::pattern, () -> MATEBlocks.foundryController,
                "foundry", RECIPES, null);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == SLOT_FLUID_IN) {
            return FluidBuckets.isEmptyBucket(stack) || FluidBuckets.getFluid(stack) == KINETIC_MITHRIL.fluidInput();
        }
        return super.isItemValidForSlot(slot, stack) && isKnownIngredient(stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return hasFormedPorts() ? super.getAccessibleSlotsFromSide(side) : NO_SLOTS;
    }
}
