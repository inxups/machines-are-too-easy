package com.pixulse.machines.machine;

import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.TileEntity;

import java.util.Arrays;

public final class ProcessingStationTile extends TileEntity implements ISidedInventory {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int INVENTORY_SIZE = 2;

    private static final int[] SLOTS_INPUT = {SLOT_INPUT};
    private static final int[] SLOTS_BOTTOM = {SLOT_OUTPUT};

    private final ItemStack[] items = new ItemStack[INVENTORY_SIZE];

    public void dropInventory() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (int i = 0; i < items.length; i++) {
            ItemStack stack = items[i];
            if (stack != null && stack.stackSize > 0) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D,
                        stack.copy()));
            }
            items[i] = null;
        }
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
        return "container.processing_station";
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
        return slot == SLOT_INPUT && ProcessingRecipeRegistry.isKnownInput(stack);
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? SLOTS_BOTTOM : SLOTS_INPUT;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return slot == SLOT_INPUT && isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot == SLOT_OUTPUT;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        Arrays.fill(items, null);
        NBTTagList list = tag.getTagList("Items");
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = (NBTTagCompound) list.tagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot >= 0 && slot < items.length) {
                items[slot] = ItemStack.loadItemStackFromNBT(entry);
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
