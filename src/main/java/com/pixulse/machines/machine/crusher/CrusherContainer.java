package com.pixulse.machines.machine.crusher;

import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

public final class CrusherContainer extends Container implements RustedEnergyContainerSync {
    private static final int ENERGY_BUFFER = 0;
    private static final int PROGRESS = 0;
    private static final int PLAYER_START = CrusherTile.INVENTORY_SIZE;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final CrusherTile tile;
    private final RustedEnergySyncTracker energySync;
    private int lastProgress = -1;
    private int progress;
    private int energy;
    private int capacity;

    public CrusherContainer(EntityPlayer player, CrusherTile tile) {
        super(player);
        this.tile = tile;
        energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());
        addSlotToContainer(new Slot(tile, CrusherTile.SLOT_INPUT, 34, 40) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return tile.isItemValidForSlot(CrusherTile.SLOT_INPUT, stack);
            }
        });
        addSlotToContainer(new Slot(tile, CrusherTile.SLOT_OUTPUT, 106, 40) {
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
        crafter.sendProgressBarUpdate(this, PROGRESS, tile.progress());
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) {
            return;
        }
        int current = tile.progress();
        if (lastProgress != current) {
            for (Object crafter : crafters) {
                ((ICrafting) crafter).sendProgressBarUpdate(this, PROGRESS, current);
            }
            lastProgress = current;
        }
        energySync.detectAndSendChanges(this, crafters);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == PROGRESS) {
            progress = value;
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY_BUFFER) {
            this.energy = energy;
            this.capacity = capacity;
        }
    }

    public int progress() {
        return progress;
    }

    public int energy() {
        return energy;
    }

    public int capacity() {
        return capacity;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.canUseGui(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = getSlot(index);
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < PLAYER_START) {
            if (!mergeItemStack(stack, PLAYER_START, PLAYER_END, index == CrusherTile.SLOT_OUTPUT)) {
                return null;
            }
        } else if (!tile.isItemValidForSlot(CrusherTile.SLOT_INPUT, stack)
                || !mergeItemStack(stack, CrusherTile.SLOT_INPUT, CrusherTile.SLOT_INPUT + 1, false)) {
            return null;
        }
        if (original.stackSize == stack.stackSize) {
            return null;
        }
        if (stack.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        slot.onPickupFromSlot(player, stack);
        return original;
    }
}
