package com.pixulse.machines.machine.crusher;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.World;

import java.util.Set;
import com.pixulse.machines.machine.SingleInputMachineTile;

public final class CrusherTile extends SingleInputMachineTile implements RustedEnergyProvider, MultiblockListener {
    private final ActivityLog activities = new ActivityLog(this);
    public static final ProcessingRecipe STEEL_DUST = new ProcessingRecipe(
            "steel_dust", MATEItems.steelIngot, -1, 1, new ItemStack(MATEItems.steelDust), 100);
    public static final java.util.List<ProcessingRecipe> RECIPES = new java.util.ArrayList<>();

    private static ProcessingRecipe find(ItemStack stack) {
        for (ProcessingRecipe recipe : RECIPES) if (recipe.matchesInputItem(stack)) return recipe;
        return null;
    }

    public static final int ENERGY_PER_TICK = 32;
    private static final int ENERGY_CAPACITY = 20_000;
    private static final int MAX_RECEIVE = 128;
    private static final int[] NO_SLOTS = {};

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0, 0, this::markDirty);
    private MultiblockHandle<CrusherTile> handle;
    private boolean formed;
    private boolean formationRequested;
    private int retryTicks;
    private int clientShape = -1;
    private int progress;
    private String progressRecipe = "";

    public void interact(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canAccessController(player)) {
            return;
        }
        if (!formed) {
            String problem = checkStructure();
            if (problem != null) {
                serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey(problem));
                return;
            }
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openCrusher(serverPlayer, this);
        activities.inspect(serverPlayer);
        return true;
    }

    boolean canUseGui(EntityPlayer player) {
        return formed && canAccessController(player);
    }

    private boolean canAccessController(EntityPlayer player) {
        return !isInvalid() && player.worldObj == worldObj && isUseableByPlayer(player)
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord)
                    & (CrusherStructure.FORMED | CrusherStructure.FACING_MASK);
            if (shape != clientShape) {
                refreshClientModel();
                clientShape = shape;
            }
            return;
        }
        if (!formed && formationRequested && retryTicks-- <= 0) {
            checkStructure();
        }
        if (!formed) {
            return;
        }
        ProcessingRecipe recipe = find(getStackInSlot(SLOT_INPUT));
        if (recipe == null || !recipe.matchesInput(getStackInSlot(SLOT_INPUT))) {
            updateVisualState(false);
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return;
        }
        if (!recipe.id().equals(progressRecipe)) {
            progressRecipe = recipe.id();
            progress = 0;
        }
        ItemStack output = getStackInSlot(SLOT_OUTPUT);
        ItemStack result = recipe.output();
        if (!canFitOutput(output, result) || energy.getEnergyStored() < ENERGY_PER_TICK) {
            updateVisualState(false);
            return;
        }
        updateVisualState(true);
        energy.extractEnergyInternal(ENERGY_PER_TICK, false);
        if (++progress >= recipe.durationTicks()) {
            progress = 0;
            decrStackSize(SLOT_INPUT, recipe.inputCount());
            activities.record(recipe.id());
            if (output == null) {
                setInventorySlotContents(SLOT_OUTPUT, recipe.outputCopy());
            } else {
                output.stackSize += result.stackSize;
                onInventoryChanged();
            }
        }
    }

    private String checkStructure() {
        retryTicks = 20;
        int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        var match = CrusherStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                CrusherStructure.front(metadata));
        if (!match.isSuccess()) {
            var failure = match.failure();
            int y = failure.worldPos().y();
            boolean unloaded = failure.unloadedChunk() && y >= 0 && y < 256;
            suspend();
            if (!unloaded) {
                setFormationRequested(false);
            }
            return unloaded ? "mate.crusher.unloaded" : "mate.crusher.structure";
        }
        for (BlockPos pos : match.positions()) {
            if (MultiblockTracker.findAt(worldObj, pos).stream().anyMatch(other -> other.owner() != this)) {
                suspend();
                setFormationRequested(false);
                return "mate.crusher.overlap";
            }
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, CrusherStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        setFormationRequested(true);
        formed = true;
        updateVisualState(false);
        return null;
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & CrusherStructure.FACING_MASK) != (newMeta & CrusherStructure.FACING_MASK))) {
            // Stop transfers and processing before the end-of-tick structure check.
            formed = false;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changedPositions) {
        if (formationRequested && !formed && !isInvalid()) {
            checkStructure();
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        if (chunkX == (xCoord >> 4) && chunkZ == (zCoord >> 4)) {
            formed = false;
            untrack();
        } else {
            suspend();
        }
    }

    @Override
    public void invalidate() {
        if (worldObj != null && worldObj.isRemote) {
            refreshClientModel();
        }
        formed = false;
        untrack();
        super.invalidate();
    }

    private void suspend() {
        formed = false;
        untrack();
        updateVisualState(false);
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void updateVisualState(boolean running) {
        if (worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.crusher.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & CrusherStructure.FACING_MASK) | (formed ? CrusherStructure.FORMED : 0)
                | (running ? CrusherStructure.RUNNING : 0);
        if (old != next) {
            boolean formationChanged = ((old ^ next) & CrusherStructure.FORMED) != 0;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, formationChanged ? 3 : 2);
        }
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 2, yCoord - 1, zCoord - 2,
                xCoord + 2, yCoord + 2, zCoord + 2);
    }

    private void setFormationRequested(boolean value) {
        if (formationRequested != value) {
            formationRequested = value;
            markDirty();
        }
    }

    private boolean canFitOutput(ItemStack output, ItemStack result) {
        int limit = Math.min(getInventoryStackLimit(), result.getMaxStackSize());
        return output == null || (output.itemID == result.itemID && output.getItemSubtype() == result.getItemSubtype()
                && ItemStack.areItemStackTagsEqual(output, result) && output.stackSize <= limit - result.stackSize);
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    RustedEnergyStorage energyBuffer() {
        return energy;
    }

    int progress() {
        return progress;
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() || !hasFormedPorts() ? null : energy;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return hasFormedPorts() ? super.getAccessibleSlotsFromSide(side) : NO_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return formed && super.canInsertItem(slot, stack, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return formed && super.canExtractItem(slot, stack, side);
    }

    private boolean hasFormedPorts() {
        if (worldObj == null) {
            return false;
        }
        return worldObj.isRemote
                ? (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & CrusherStructure.FORMED) != 0
                : formed;
    }

    @Override
    public String getUnlocalizedInvName() {
        return "container.crusher";
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && find(stack) != null;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        progressRecipe = tag.getString("ProcessRecipe");
        progress = Math.max(0, Math.min(STEEL_DUST.durationTicks() - 1, tag.getInteger("Progress")));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        tag.setString("ProcessRecipe", progressRecipe);
        tag.setInteger("Progress", progress);
    }
}
