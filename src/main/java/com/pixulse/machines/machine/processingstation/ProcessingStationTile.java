package com.pixulse.machines.machine.processingstation;

import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import net.minecraft.ItemStack;
import com.pixulse.machines.machine.SingleInputMachineTile;

public final class ProcessingStationTile extends SingleInputMachineTile {
    @Override
    public String getUnlocalizedInvName() {
        return "container.processing_station";
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && ProcessingRecipeRegistry.isKnownInput(stack);
    }
}
