package com.pixulse.machines.machine.processingstation;

import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

import java.util.List;

public final class ProcessingStationContainer extends Container {
    private static final int PROGRESS_SELECTED_RECIPE = 0;
    private static final int PROGRESS_CRAFT_TIME = 1;
    private static final int PROGRESS_CRAFT_TIME_TOTAL = 2;

    private final ProcessingStationTile tile;
    public int selectedRecipeIndex = -1;
    public int craftTime = 0;
    public int craftTimeTotal = 0;

    private int lastSelectedRecipeIndex = -2;
    private int lastCraftTime = -1;
    private int lastCraftTimeTotal = -1;
    private int lastInputItemId = -1;
    private int lastInputSubtype = -1;
    private long lastTickWorldTime = Long.MIN_VALUE;

    public ProcessingStationContainer(EntityPlayer player, ProcessingStationTile tile) {
        super(player);
        this.tile = tile;

        addSlotToContainer(new Slot(tile, ProcessingStationTile.SLOT_INPUT, 18, 40) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return ProcessingRecipeRegistry.isKnownInput(stack);
            }
        });
        addSlotToContainer(new Slot(tile, ProcessingStationTile.SLOT_OUTPUT, 142, 40) {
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

        ItemStack initialInput = tile.getStackInSlot(ProcessingStationTile.SLOT_INPUT);
        if (initialInput != null) {
            lastInputItemId = initialInput.itemID;
            lastInputSubtype = initialInput.getItemSubtype();
        }
    }

    public List<ProcessingRecipe> getAvailableRecipes() {
        return ProcessingRecipeRegistry.getMatchingRecipes(tile.getStackInSlot(ProcessingStationTile.SLOT_INPUT));
    }

    public boolean canAcceptOutput(ProcessingRecipe recipe) {
        if (recipe == null) {
            return false;
        }
        ItemStack result = recipe.outputCopy();
        ItemStack output = tile.getStackInSlot(ProcessingStationTile.SLOT_OUTPUT);
        if (output == null) {
            return true;
        }
        if (output.itemID != result.itemID || output.getItemSubtype() != result.getItemSubtype()
                || !ItemStack.areItemStackTagsEqual(output, result)) {
            return false;
        }
        int combined = output.stackSize + result.stackSize;
        return combined <= tile.getInventoryStackLimit() && combined <= output.getMaxStackSize();
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int buttonId) {
        List<ProcessingRecipe> recipes = getAvailableRecipes();
        if (buttonId == -1 || buttonId == selectedRecipeIndex) {
            selectedRecipeIndex = -1;
            craftTime = 0;
            craftTimeTotal = 0;
            return true;
        }
        if (buttonId >= 0 && buttonId < recipes.size()) {
            selectedRecipeIndex = buttonId;
            craftTime = 0;
            craftTimeTotal = Math.max(1, recipes.get(buttonId).durationTicks());
            ItemStack input = tile.getStackInSlot(ProcessingStationTile.SLOT_INPUT);
            lastInputItemId = input == null ? -1 : input.itemID;
            lastInputSubtype = input == null ? -1 : input.getItemSubtype();
            return true;
        }
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world == null || world.isRemote) {
            return;
        }
        long now = world.getTotalWorldTime();
        if (now == lastTickWorldTime) {
            return;
        }
        lastTickWorldTime = now;
        tickProcessing();
    }

    private void tickProcessing() {
        ItemStack input = tile.getStackInSlot(ProcessingStationTile.SLOT_INPUT);
        int itemId = input == null ? -1 : input.itemID;
        int subtype = input == null ? -1 : input.getItemSubtype();
        if (itemId != lastInputItemId || subtype != lastInputSubtype) {
            selectedRecipeIndex = -1;
            craftTime = 0;
            craftTimeTotal = 0;
            lastInputItemId = itemId;
            lastInputSubtype = subtype;
            return;
        }
        if (selectedRecipeIndex < 0) {
            craftTime = 0;
            craftTimeTotal = 0;
            return;
        }
        List<ProcessingRecipe> recipes = getAvailableRecipes();
        if (selectedRecipeIndex >= recipes.size()) {
            selectedRecipeIndex = -1;
            craftTime = 0;
            craftTimeTotal = 0;
            return;
        }
        ProcessingRecipe recipe = recipes.get(selectedRecipeIndex);
        craftTimeTotal = Math.max(1, recipe.durationTicks());
        if (!recipe.matchesInput(input) || !canAcceptOutput(recipe)) {
            craftTime = 0;
            return;
        }
        craftTime++;
        if (craftTime >= craftTimeTotal) {
            craftTime = 0;
            completeCraft(recipe);
        }
    }

    private void completeCraft(ProcessingRecipe recipe) {
        tile.decrStackSize(ProcessingStationTile.SLOT_INPUT, recipe.inputCount());
        ItemStack result = recipe.outputCopy();
        ItemStack output = tile.getStackInSlot(ProcessingStationTile.SLOT_OUTPUT);
        if (output == null) {
            tile.setInventorySlotContents(ProcessingStationTile.SLOT_OUTPUT, result);
        } else {
            output.stackSize += result.stackSize;
            tile.onInventoryChanged();
        }
        if (tile.getStackInSlot(ProcessingStationTile.SLOT_INPUT) == null) {
            selectedRecipeIndex = -1;
            craftTimeTotal = 0;
            lastInputItemId = -1;
            lastInputSubtype = -1;
        }
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        selectedRecipeIndex = -1;
        craftTime = 0;
        craftTimeTotal = 0;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        crafter.sendProgressBarUpdate(this, PROGRESS_SELECTED_RECIPE, selectedRecipeIndex);
        crafter.sendProgressBarUpdate(this, PROGRESS_CRAFT_TIME, craftTime);
        crafter.sendProgressBarUpdate(this, PROGRESS_CRAFT_TIME_TOTAL, craftTimeTotal);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (Object obj : crafters) {
            if (!(obj instanceof ICrafting crafter)) {
                continue;
            }
            if (lastSelectedRecipeIndex != selectedRecipeIndex) {
                crafter.sendProgressBarUpdate(this, PROGRESS_SELECTED_RECIPE, selectedRecipeIndex);
            }
            if (lastCraftTime != craftTime) {
                crafter.sendProgressBarUpdate(this, PROGRESS_CRAFT_TIME, craftTime);
            }
            if (lastCraftTimeTotal != craftTimeTotal) {
                crafter.sendProgressBarUpdate(this, PROGRESS_CRAFT_TIME_TOTAL, craftTimeTotal);
            }
        }
        lastSelectedRecipeIndex = selectedRecipeIndex;
        lastCraftTime = craftTime;
        lastCraftTimeTotal = craftTimeTotal;
    }

    @Override
    public void updateProgressBar(int id, int value) {
        switch (id) {
            case PROGRESS_SELECTED_RECIPE -> selectedRecipeIndex = value;
            case PROGRESS_CRAFT_TIME -> craftTime = value;
            case PROGRESS_CRAFT_TIME_TOTAL -> craftTimeTotal = value;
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

            if (index == ProcessingStationTile.SLOT_OUTPUT) {
                if (!mergeItemStack(stack, 2, 38, true)) {
                    return null;
                }
                slot.onSlotChange(stack, original);
            } else if (index == ProcessingStationTile.SLOT_INPUT) {
                if (!mergeItemStack(stack, 2, 38, false)) {
                    return null;
                }
            } else {
                if (ProcessingRecipeRegistry.isKnownInput(stack)) {
                    if (!mergeItemStack(stack, 0, 1, false)) {
                        return null;
                    }
                } else if (index < 29) {
                    if (!mergeItemStack(stack, 29, 38, false)) {
                        return null;
                    }
                } else if (!mergeItemStack(stack, 2, 29, false)) {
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
