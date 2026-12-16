package com.pixulse.machines.machine.basicalloyfurnace;

import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import net.minecraft.Block;
import net.minecraft.BlockMantleOrCore;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Arrays;

public final class BasicAlloyFurnaceTile extends TileEntity implements ISidedInventory {
    public static final int SLOT_INPUT_A = 0;
    public static final int SLOT_INPUT_B = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int INVENTORY_SIZE = 3;

    public static final int TIER = 1;
    public static final int HEAT_LEVEL_NONE = 0;
    public static final int HEAT_LEVEL_LAVA = 1;
    public static final int HEAT_LEVEL_MANTLE = 2;
    public static final int HEAT_LEVEL_CORE = 3;
    public static final int MAX_HEAT_LEVEL = HEAT_LEVEL_CORE;

    private static final int SLOT_LAYOUT_NO_FUEL = 2;
    private static final int DEFAULT_COOK_TIME = 200;
    private static final int ANIMATION_PERIOD_TICKS = 40;
    private static final int[] SLOTS_ALL = {SLOT_INPUT_A, SLOT_INPUT_B, SLOT_OUTPUT};

    private final ItemStack[] items = new ItemStack[INVENTORY_SIZE];
    private ItemStack legacyFuel;
    private AlloyRecipe activeRecipe;

    private void selectRecipe(AlloyRecipe recipe) {
        if (recipe != activeRecipe) {
            cookTime = 0;
            activeRecipe = recipe;
        }
    }
    public int heatLevel;
    public int cookTime;
    public int cookTimeTotal = DEFAULT_COOK_TIME;
    private int clientRunTicks;

    public static int heatLevelBelow(World world, int x, int y, int z) {
        if (world == null || y <= 0) {
            return HEAT_LEVEL_NONE;
        }
        int blockId = world.getBlockId(x, y - 1, z);
        if (blockId <= 0 || blockId >= Block.blocksList.length) {
            return HEAT_LEVEL_NONE;
        }
        Block block = Block.blocksList[blockId];
        if (block == null) {
            return HEAT_LEVEL_NONE;
        }
        if (block == Block.lavaStill || block == Block.lavaMoving) {
            return HEAT_LEVEL_LAVA;
        }
        int metadata = world.getBlockMetadata(x, y - 1, z);
        if (BlockMantleOrCore.isMantle(block, metadata)) {
            return HEAT_LEVEL_MANTLE;
        }
        if (BlockMantleOrCore.isCore(block, metadata)) {
            return HEAT_LEVEL_CORE;
        }
        return HEAT_LEVEL_NONE;
    }

    public static String heatSourceTranslationKey(int level) {
        return switch (level) {
            case HEAT_LEVEL_LAVA -> "mate.heat_source.lava";
            case HEAT_LEVEL_MANTLE -> "mate.heat_source.mantle";
            case HEAT_LEVEL_CORE -> "mate.heat_source.core";
            default -> "mate.heat_source.none";
        };
    }

    public int refreshHeatLevel() {
        if (worldObj != null && !worldObj.isRemote) {
            heatLevel = heatLevelBelow(worldObj, xCoord, yCoord, zCoord);
        }
        return heatLevel;
    }

    public AlloyRecipeRegistry.MatchResult currentMatch() {
        if (items[SLOT_INPUT_A] == null && items[SLOT_INPUT_B] == null) return null;
        return AlloyRecipeRegistry.findMatch(new ItemStack[]{items[SLOT_INPUT_A], items[SLOT_INPUT_B]}, TIER);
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
        boolean dirty = false;
        if (legacyFuel != null) {
            if (legacyFuel.stackSize > 0) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D,
                        legacyFuel.copy()));
            }
            legacyFuel = null;
            dirty = true;
        }

        boolean wasLit = BasicAlloyFurnaceBlock.isLit(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        heatLevel = heatLevelBelow(worldObj, xCoord, yCoord, zCoord);
        AlloyRecipeRegistry.MatchResult match = currentMatch();
        boolean smelting = canSmelt(match, heatLevel);

        if (smelting) {
            selectRecipe(match.recipe());
            cookTimeTotal = Math.max(1, match.recipe().durationTicks());
            cookTime++;
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            if (cookTime >= cookTimeTotal) {
                cookTime = 0;
                smelt(match);
                dirty = true;
            }
        } else if (cookTime != 0) {
            selectRecipe(null);
            dirty = true;
        }

        if (wasLit != smelting) {
            BasicAlloyFurnaceBlock.setLit(worldObj, xCoord, yCoord, zCoord, smelting);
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
        ItemStack result = match.recipe().output();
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
        if (legacyFuel != null && legacyFuel.stackSize > 0) {
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D,
                    legacyFuel.copy()));
        }
        legacyFuel = null;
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
        return slot == SLOT_INPUT_A || slot == SLOT_INPUT_B;
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
        legacyFuel = null;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return SLOTS_ALL;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot == SLOT_OUTPUT;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        Arrays.fill(items, null);
        legacyFuel = null;
        boolean legacyLayout = tag.getByte("SlotLayout") < SLOT_LAYOUT_NO_FUEL;
        NBTTagList list = tag.getTagList("Items");
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = (NBTTagCompound) list.tagAt(i);
            int slot = entry.getByte("Slot") & 255;
            ItemStack loaded = ItemStack.loadItemStackFromNBT(entry);
            if (legacyLayout) {
                switch (slot) {
                    case 0 -> items[SLOT_INPUT_A] = loaded;
                    case 1 -> items[SLOT_INPUT_B] = loaded;
                    case 2 -> legacyFuel = loaded;
                    case 3 -> items[SLOT_OUTPUT] = loaded;
                    default -> {
                    }
                }
            } else if (slot >= 0 && slot < items.length) {
                items[slot] = loaded;
            }
        }
        heatLevel = Math.max(0, tag.getInteger("HeatLevel"));
        cookTime = Math.max(0, tag.getInteger("CookTime"));
        int loadedTotal = tag.getInteger("CookTimeTotal");
        cookTimeTotal = loadedTotal > 0 ? loadedTotal : DEFAULT_COOK_TIME;
        activeRecipe = null;
        if (cookTime > 0) {
            var match = currentMatch();
            if (match != null && match.recipe().durationTicks() == loadedTotal && cookTime < loadedTotal
                    && (!tag.hasKey("AlloyRecipe") || match.recipe().progressKey().equals(tag.getString("AlloyRecipe")))) {
                activeRecipe = match.recipe();
            } else cookTime = 0;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("SlotLayout", (byte) SLOT_LAYOUT_NO_FUEL);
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
        tag.setInteger("HeatLevel", heatLevel);
        if (cookTime > 0 && activeRecipe != null) tag.setString("AlloyRecipe", activeRecipe.progressKey());
        else tag.removeTag("AlloyRecipe");
        tag.setInteger("CookTime", cookTime);
        tag.setInteger("CookTimeTotal", cookTimeTotal);
    }
}
