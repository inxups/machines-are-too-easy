package com.pixulse.machines.machine.gravitic.hatch;

import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.TileEntity;

import java.util.Arrays;

public final class GraviticItemHatchTile extends TileEntity implements ISidedInventory {
    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 2;
    public static final int INVENTORY_SIZE = INPUT_SLOTS + OUTPUT_SLOTS;
    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5};

    private final ItemStack[] items = new ItemStack[INVENTORY_SIZE];

    public void dropInventory() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (int i = 0; i < items.length; i++) {
            ItemStack stack = items[i];
            if (stack == null || stack.stackSize <= 0) {
                continue;
            }
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, stack.copy()));
            items[i] = null;
        }
        onInventoryChanged();
    }

    public boolean canInsertOutput(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return false;
        }
        int remaining = stack.stackSize;
        for (int slot = INPUT_SLOTS; slot < INVENTORY_SIZE; slot++) {
            ItemStack existing = items[slot];
            if (existing == null) {
                remaining -= Math.min(getInventoryStackLimit(), stack.getMaxStackSize());
            } else if (existing.itemID == stack.itemID && existing.getItemSubtype() == stack.getItemSubtype()
                    && ItemStack.areItemStackTagsEqual(existing, stack)) {
                int cap = Math.min(getInventoryStackLimit(), existing.getMaxStackSize());
                remaining -= Math.max(0, cap - existing.stackSize);
            }
            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    public ItemStack insertOutput(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return null;
        }
        ItemStack remaining = stack.copy();
        for (int slot = INPUT_SLOTS; slot < INVENTORY_SIZE && remaining.stackSize > 0; slot++) {
            ItemStack existing = items[slot];
            if (existing != null && existing.itemID == remaining.itemID
                    && existing.getItemSubtype() == remaining.getItemSubtype()
                    && ItemStack.areItemStackTagsEqual(existing, remaining)) {
                int cap = Math.min(getInventoryStackLimit(), existing.getMaxStackSize());
                int add = Math.min(remaining.stackSize, Math.max(0, cap - existing.stackSize));
                if (add > 0) {
                    existing.stackSize += add;
                    remaining.stackSize -= add;
                }
            }
        }
        for (int slot = INPUT_SLOTS; slot < INVENTORY_SIZE && remaining.stackSize > 0; slot++) {
            if (items[slot] == null) {
                int add = Math.min(remaining.stackSize, Math.min(getInventoryStackLimit(), remaining.getMaxStackSize()));
                ItemStack placed = remaining.copy();
                placed.stackSize = add;
                items[slot] = placed;
                remaining.stackSize -= add;
            }
        }
        onInventoryChanged();
        return remaining.stackSize <= 0 ? null : remaining;
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < items.length ? items[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || amount <= 0) {
            return null;
        }
        if (stack.stackSize <= amount) {
            items[slot] = null;
            onInventoryChanged();
            return stack;
        }
        ItemStack split = stack.splitStack(amount);
        if (stack.stackSize <= 0) {
            items[slot] = null;
        }
        onInventoryChanged();
        return split;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = getStackInSlot(slot);
        items[slot] = null;
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.length) {
            return;
        }
        items[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        onInventoryChanged();
    }

    @Override
    public String getUnlocalizedInvName() {
        return "tile.gravitic_item_hatch.name";
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot >= 0 && slot < INPUT_SLOTS;
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot >= INPUT_SLOTS && slot < INVENTORY_SIZE;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        Arrays.fill(items, null);
        NBTTagList list = tag.getTagList("Items");
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.tagCount(); i++) {
            if (list.tagAt(i) instanceof NBTTagCompound entry) {
                int slot = entry.getByte("Slot") & 255;
                if (slot < items.length) {
                    items[slot] = ItemStack.loadItemStackFromNBT(entry);
                }
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) slot);
            items[slot].writeToNBT(entry);
            list.appendTag(entry);
        }
        tag.setTag("Items", list);
    }
}
