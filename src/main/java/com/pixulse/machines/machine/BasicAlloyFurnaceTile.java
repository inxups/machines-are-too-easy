package com.pixulse.machines.machine;

import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.ISidedInventory;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.TileEntity;
import net.minecraft.TileEntityFurnace;

import java.util.Arrays;

public final class BasicAlloyFurnaceTile extends TileEntity implements ISidedInventory {
    public static final int SLOT_INPUT_A = 0;
    public static final int SLOT_INPUT_B = 1;
    public static final int SLOT_FUEL = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int INVENTORY_SIZE = 4;

    public static final int TIER = 1;
    public static final int MAX_HEAT_LEVEL = TileEntityFurnace.HEAT_LEVEL_LAVA;

    private static final int DEFAULT_COOK_TIME = 200;
    private static final int ANIMATION_PERIOD_TICKS = 40;
    private static final int[] SLOTS_TOP = {SLOT_INPUT_A, SLOT_INPUT_B};
    private static final int[] SLOTS_SIDES = {SLOT_FUEL};
    private static final int[] SLOTS_BOTTOM = {SLOT_OUTPUT, SLOT_FUEL};

    private final ItemStack[] items = new ItemStack[INVENTORY_SIZE];
    public int burnTime;
    public int currentItemBurnTime;
    public int heatLevel;
    public int cookTime;
    public int cookTimeTotal = DEFAULT_COOK_TIME;
    private int clientRunTicks;

    public static int getItemBurnTime(ItemStack stack) {
        return stack == null ? 0 : stack.getItem().getBurnTime(stack);
    }

    public static int getItemHeatLevel(ItemStack stack) {
        return stack == null ? 0 : stack.getItem().getHeatLevel(stack);
    }

    public static boolean isItemFuel(ItemStack stack) {
        int level = getItemHeatLevel(stack);
        return getItemBurnTime(stack) > 0 && level > 0 && level <= MAX_HEAT_LEVEL;
    }

    public boolean isBurning() {
        return burnTime > 0;
    }

    public int getBurnTimeRemainingScaled(int scale) {
        int total = currentItemBurnTime <= 0 ? DEFAULT_COOK_TIME : currentItemBurnTime;
        return burnTime * scale / total;
    }

    public int getCookProgressScaled(int scale) {
        return cookTimeTotal <= 0 ? 0 : cookTime * scale / cookTimeTotal;
    }

    public double clientAnimationTime(float partialTick) {
        return (clientRunTicks + partialTick) / 20.0;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            clientRunTicks = BasicAlloyFurnaceBlock.isLit(metadata)
                    ? (clientRunTicks + 1) % ANIMATION_PERIOD_TICKS
                    : 0;
            return;
        }
        boolean wasBurning = isBurning();
        boolean dirty = false;

        if (burnTime > 0) {
            burnTime--;
            if (burnTime == 0) {
                heatLevel = 0;
            }
        }

        ItemStack[] inputSlots = new ItemStack[]{items[SLOT_INPUT_A], items[SLOT_INPUT_B]};
        AlloyRecipeRegistry.MatchResult match = AlloyRecipeRegistry.findMatch(inputSlots, TIER);

        if (burnTime == 0 && isItemFuel(items[SLOT_FUEL]) && canSmelt(match, getItemHeatLevel(items[SLOT_FUEL]))) {
            burnTime = currentItemBurnTime = getItemBurnTime(items[SLOT_FUEL]);
            heatLevel = getItemHeatLevel(items[SLOT_FUEL]);
            items[SLOT_FUEL].stackSize--;
            if (items[SLOT_FUEL].stackSize <= 0) {
                Item containerItem = items[SLOT_FUEL].getItem().getContainerItem();
                items[SLOT_FUEL] = containerItem != null ? new ItemStack(containerItem) : null;
            }
            dirty = true;
        }

        if (isBurning() && canSmelt(match, heatLevel)) {
            cookTimeTotal = Math.max(1, match.recipe().durationTicks());
            cookTime++;
            if (cookTime >= cookTimeTotal) {
                cookTime = 0;
                smelt(match);
                dirty = true;
            }
        } else {
            cookTime = 0;
        }

        if (wasBurning != isBurning()) {
            BasicAlloyFurnaceBlock.setLit(worldObj, xCoord, yCoord, zCoord, isBurning());
            dirty = true;
        }

        if (dirty) {
            onInventoryChanged();
        }
    }

    private boolean canSmelt(AlloyRecipeRegistry.MatchResult match, int availableHeatLevel) {
        if (match == null || availableHeatLevel < match.recipe().minHeatLevel()) {
            return false;
        }
        ItemStack result = match.recipe().outputCopy();
        ItemStack output = items[SLOT_OUTPUT];
        if (output == null) {
            return true;
        }
        if (output.itemID != result.itemID || output.getItemSubtype() != result.getItemSubtype()
                || !ItemStack.areItemStackTagsEqual(output, result)) {
            return false;
        }
        int combined = output.stackSize + result.stackSize;
        return combined <= getInventoryStackLimit() && combined <= output.getMaxStackSize();
    }

    private void smelt(AlloyRecipeRegistry.MatchResult match) {
        int[] consumeCounts = match.consumeCounts();
        for (int slot = SLOT_INPUT_A; slot <= SLOT_INPUT_B; slot++) {
            int consume = consumeCounts[slot];
            if (consume <= 0 || items[slot] == null) {
                continue;
            }
            items[slot].stackSize -= consume;
            if (items[slot].stackSize <= 0) {
                items[slot] = null;
            }
        }

        ItemStack result = match.recipe().outputCopy();
        if (items[SLOT_OUTPUT] == null) {
            items[SLOT_OUTPUT] = result;
        } else {
            items[SLOT_OUTPUT].stackSize += result.stackSize;
        }
    }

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
        return "container.basic_alloy_furnace";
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
        if (slot == SLOT_OUTPUT) {
            return false;
        }
        if (slot == SLOT_FUEL) {
            return isItemFuel(stack);
        }
        return slot == SLOT_INPUT_A || slot == SLOT_INPUT_B;
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        if (side == 0) {
            return SLOTS_BOTTOM;
        }
        return side == 1 ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return side != 0 || slot != SLOT_FUEL || !isItemFuel(stack);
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
        burnTime = Math.max(0, tag.getInteger("BurnTime"));
        currentItemBurnTime = Math.max(0, tag.getInteger("BurnTimeTotal"));
        heatLevel = Math.max(0, tag.getInteger("HeatLevel"));
        cookTime = Math.max(0, tag.getInteger("CookTime"));
        int loadedTotal = tag.getInteger("CookTimeTotal");
        cookTimeTotal = loadedTotal > 0 ? loadedTotal : DEFAULT_COOK_TIME;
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
        tag.setInteger("BurnTime", burnTime);
        tag.setInteger("BurnTimeTotal", currentItemBurnTime);
        tag.setInteger("HeatLevel", heatLevel);
        tag.setInteger("CookTime", cookTime);
        tag.setInteger("CookTimeTotal", cookTimeTotal);
    }
}
