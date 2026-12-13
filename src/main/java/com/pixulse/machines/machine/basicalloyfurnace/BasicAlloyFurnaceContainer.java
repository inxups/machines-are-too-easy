package com.pixulse.machines.machine.basicalloyfurnace;

import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

public final class BasicAlloyFurnaceContainer extends Container {
    private static final int PROGRESS_COOK_TIME = 0;
    private static final int PROGRESS_COOK_TIME_TOTAL = 1;
    private static final int PROGRESS_HEAT_LEVEL = 2;

    private final BasicAlloyFurnaceTile tile;
    private int lastCookTime;
    private int lastCookTimeTotal;
    private int lastHeatLevel;

    public BasicAlloyFurnaceContainer(EntityPlayer player, BasicAlloyFurnaceTile tile) {
        super(player);
        this.tile = tile;

        addSlotToContainer(new Slot(tile, BasicAlloyFurnaceTile.SLOT_INPUT_A, 36, 24));
        addSlotToContainer(new Slot(tile, BasicAlloyFurnaceTile.SLOT_INPUT_B, 60, 24));
        addSlotToContainer(new Slot(tile, BasicAlloyFurnaceTile.SLOT_OUTPUT, 118, 24) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 95 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 152));
        }
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        int heatLevel = tile.refreshHeatLevel();
        crafter.sendProgressBarUpdate(this, PROGRESS_COOK_TIME, tile.cookTime);
        crafter.sendProgressBarUpdate(this, PROGRESS_COOK_TIME_TOTAL, tile.cookTimeTotal);
        crafter.sendProgressBarUpdate(this, PROGRESS_HEAT_LEVEL, heatLevel);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (Object obj : crafters) {
            if (!(obj instanceof ICrafting crafter)) {
                continue;
            }
            if (lastCookTime != tile.cookTime) {
                crafter.sendProgressBarUpdate(this, PROGRESS_COOK_TIME, tile.cookTime);
            }
            if (lastCookTimeTotal != tile.cookTimeTotal) {
                crafter.sendProgressBarUpdate(this, PROGRESS_COOK_TIME_TOTAL, tile.cookTimeTotal);
            }
            if (lastHeatLevel != tile.heatLevel) {
                crafter.sendProgressBarUpdate(this, PROGRESS_HEAT_LEVEL, tile.heatLevel);
            }
        }
        lastCookTime = tile.cookTime;
        lastCookTimeTotal = tile.cookTimeTotal;
        lastHeatLevel = tile.heatLevel;
    }

    @Override
    public void updateProgressBar(int id, int value) {
        switch (id) {
            case PROGRESS_COOK_TIME -> tile.cookTime = value;
            case PROGRESS_COOK_TIME_TOTAL -> tile.cookTimeTotal = value;
            case PROGRESS_HEAT_LEVEL -> tile.heatLevel = value;
            default -> {
            }
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack original = null;
        Slot slot = getSlot(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            original = stack.copy();

            if (index == BasicAlloyFurnaceTile.SLOT_OUTPUT) {
                if (!mergeItemStack(stack, 3, 39, true)) {
                    return null;
                }
                slot.onSlotChange(stack, original);
            } else if (index >= 0 && index < 3) {
                if (!mergeItemStack(stack, 3, 39, false)) {
                    return null;
                }
            } else {
                if (AlloyRecipeRegistry.isKnownIngredient(stack, BasicAlloyFurnaceTile.TIER)) {
                    if (!mergeItemStack(stack, 0, 2, false)) {
                        return null;
                    }
                } else if (index < 30) {
                    if (!mergeItemStack(stack, 30, 39, false)) {
                        return null;
                    }
                } else if (!mergeItemStack(stack, 3, 30, false)) {
                    return null;
                }
            }

            if (stack.stackSize <= 0) {
                slot.putStack(null);
            } else {
                slot.onSlotChanged();
            }

            if (stack.stackSize == original.stackSize) {
                return null;
            }
            slot.onPickupFromSlot(player, stack);
        }
        return original;
    }
}
