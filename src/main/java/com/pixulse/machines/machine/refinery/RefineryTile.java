package com.pixulse.machines.machine.refinery;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.recipe.RefineryRecipe;
import com.pixulse.machines.recipe.RefineryRecipeRegistry;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.World;

import java.util.Set;
import com.pixulse.machines.machine.SingleInputMachineTile;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;

public final class RefineryTile extends SingleInputMachineTile implements RustedEnergyProvider, MultiblockListener {
    private final ActivityLog activities = new ActivityLog(this);
    public static final int OUTPUT_SLOT = 0;
    private static final int DEFAULT_PROGRESS_TOTAL = 200;
    private static final int ENERGY_CAPACITY = 40_000;
    private static final int MAX_RECEIVE = 128;
    private static final int OUTPUT_SIDE = EnumFace.BOTTOM.ordinal();
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};
    private static final int[] NO_SLOTS = {};

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0, 0, this::markDirty);
    private MultiblockHandle<RefineryTile> handle;
    private boolean formed;
    private boolean formationRequested;
    private int retryTicks;
    private int clientShape = -1;
    private FluidTank inputTank;
    private FluidTank outputTank;
    private int progress;
    private int progressTotal = DEFAULT_PROGRESS_TOTAL;
    private int activeEnergyPerTick;
    private String activeRecipeId;

    public RefineryTile() {
        super(1);
    }

    public void interact(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canAccessController(player)) {
            return;
        }
        if (!formed) {
            ChatMessageComponent problem = checkStructure();
            if (problem != null) {
                serverPlayer.sendChatToPlayer(problem);
                return;
            }
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openRefinery(serverPlayer, this);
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
                    & (RefineryStructure.FORMED | RefineryStructure.FACING_MASK);
            if (shape != clientShape) {
                clientShape = shape;
                refreshClientModel();
            }
            return;
        }
        if (!formed && formationRequested && retryTicks-- <= 0) {
            checkStructure();
        }
        if (formed) {
            updateVisualState(refine());
        }
    }

    private boolean refine() {
        if (inputTank == null || outputTank == null) {
            return false;
        }
        RefineryRecipe recipe = RefineryRecipeRegistry.findMatch(inputTank.getFluid(), inputTank.getAmount());
        if (recipe == null) {
            RefineryRecipe active = RefineryRecipeRegistry.findById(activeRecipeId);
            if (active == null || (!inputTank.isEmpty() && inputTank.getFluid() != active.inputFluid())) {
                progress = 0;
                activeRecipeId = null;
                progressTotal = DEFAULT_PROGRESS_TOTAL;
                activeEnergyPerTick = 0;
            } else {
                progressTotal = active.durationTicks();
                activeEnergyPerTick = active.energyPerTick();
            }
            return false;
        }

        if (activeRecipeId != null && !activeRecipeId.equals(recipe.id())) {
            progress = 0;
        }
        activeRecipeId = recipe.id();
        progressTotal = recipe.durationTicks();
        activeEnergyPerTick = recipe.energyPerTick();

        if (energy.getEnergyStored() < recipe.energyPerTick()) {
            return false;
        }
        if (recipe.hasItemOutput() && !canAcceptItemOutput(recipe)) {
            return false;
        }
        if (recipe.hasFluidOutput()
                && outputTank.fill(recipe.outputFluid(), recipe.outputFluidAmount(), true) != recipe.outputFluidAmount()) {
            return false;
        }

        if (recipe.energyPerTick() > 0) {
            energy.extractEnergyInternal(recipe.energyPerTick(), false);
        }
        if (++progress >= recipe.durationTicks()) {
            progress = 0;
            inputTank.drain(recipe.inputFluid(), recipe.inputAmount(), false);
            if (recipe.hasItemOutput()) {
                ItemStack output = getStackInSlot(OUTPUT_SLOT);
                ItemStack produced = recipe.outputItemCopy();
                if (output == null) {
                    setInventorySlotContents(OUTPUT_SLOT, produced);
                } else {
                    output.stackSize += produced.stackSize;
                    onInventoryChanged();
                }
            }
            if (recipe.hasFluidOutput()) {
                outputTank.fill(recipe.outputFluid(), recipe.outputFluidAmount(), false);
                activities.record("refine");
            }
            markDirty();
        } else if (recipe.energyPerTick() == 0) {
            markDirty();
        }
        return true;
    }

    private boolean canAcceptItemOutput(RefineryRecipe recipe) {
        ItemStack produced = recipe.outputItem();
        ItemStack output = getStackInSlot(OUTPUT_SLOT);
        if (output == null) {
            return produced.stackSize <= Math.min(getInventoryStackLimit(), produced.getMaxStackSize());
        }
        if (output.itemID != produced.itemID || output.getItemSubtype() != produced.getItemSubtype()
                || !ItemStack.areItemStackTagsEqual(output, produced)) {
            return false;
        }
        int combined = output.stackSize + produced.stackSize;
        return combined <= getInventoryStackLimit() && combined <= output.getMaxStackSize();
    }

    private ChatMessageComponent checkStructure() {
        retryTicks = 20;
        int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        var match = RefineryStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                RefineryStructure.front(metadata));
        if (!match.isSuccess()) {
            var failure = match.failure();
            BlockPos pos = failure.worldPos();
            boolean withinWorld = pos.y() >= 0 && pos.y() < 256;
            boolean unloaded = failure.unloadedChunk() && withinWorld;
            suspend();
            if (!unloaded) {
                setFormationRequested(false);
            }
            String key = !withinWorld ? "mate.refinery.height_limit"
                    : unloaded ? "mate.refinery.unloaded" : "mate.refinery.structure";
            return structureMessage(key, pos, RefineryStructure.expectedPartName(failure.localPos()));
        }
        for (BlockPos pos : match.positions()) {
            if (MultiblockTracker.findAt(worldObj, pos).stream().anyMatch(other -> other.owner() != this)) {
                suspend();
                setFormationRequested(false);
                Block block = Block.blocksList[worldObj.getBlockId(pos.x(), pos.y(), pos.z())];
                return structureMessage("mate.refinery.overlap", pos, block);
            }
        }
        BlockPos origin = new BlockPos(xCoord, yCoord, zCoord);
        var rotation = RefineryStructure.rotation(metadata);
        BlockPos inputTankPos = origin.add(rotation.rotate(RefineryStructure.INPUT_TANK));
        if (!(worldObj.getBlockTileEntity(inputTankPos.x(), inputTankPos.y(), inputTankPos.z()) instanceof FluidTankTile inputTile)) {
            suspend();
            setFormationRequested(false);
            return structureMessage("mate.refinery.structure", inputTankPos, MATEBlocks.kineticMithrilFluidTank);
        }
        BlockPos outputTankPos = origin.add(rotation.rotate(RefineryStructure.OUTPUT_TANK));
        if (!(worldObj.getBlockTileEntity(outputTankPos.x(), outputTankPos.y(), outputTankPos.z()) instanceof FluidTankTile outputTile)) {
            suspend();
            setFormationRequested(false);
            return structureMessage("mate.refinery.structure", outputTankPos, MATEBlocks.kineticMithrilFluidTank);
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, RefineryStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        setFormationRequested(true);
        inputTank = inputTile.tank();
        outputTank = outputTile.tank();
        formed = true;
        updateVisualState(false);
        return null;
    }

    private static ChatMessageComponent structureMessage(String key, BlockPos pos, Block block) {
        return structureMessage(key, pos, block.getUnlocalizedName() + ".name");
    }

    private static ChatMessageComponent structureMessage(String key, BlockPos pos, String partName) {
        return ChatMessageComponent.createFromTranslationWithSubstitutions(key, pos.toShortString(),
                ChatMessageComponent.createFromTranslationKey(partName));
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & RefineryStructure.FACING_MASK) != (newMeta & RefineryStructure.FACING_MASK))) {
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
        untrack();
        super.invalidate();
    }

    private void suspend() {
        untrack();
        updateVisualState(false);
    }

    private void untrack() {
        formed = false;
        inputTank = null;
        outputTank = null;
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void updateVisualState(boolean running) {
        if (worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.refineryController.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & RefineryStructure.FACING_MASK) | (formed ? RefineryStructure.FORMED : 0)
                | (running ? RefineryStructure.RUNNING : 0);
        if (old != next) {
            boolean formationChanged = ((old ^ next) & RefineryStructure.FORMED) != 0;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, formationChanged ? 3 : 2);
        }
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 2, yCoord - 1, zCoord - 2,
                xCoord + 2, yCoord + 3, zCoord + 2);
    }

    private void setFormationRequested(boolean value) {
        if (formationRequested != value) {
            formationRequested = value;
            markDirty();
        }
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

    int progressTotal() {
        return progressTotal;
    }

    int activeEnergyPerTick() {
        return activeEnergyPerTick;
    }

    FluidTank inputTank() {
        return formed ? inputTank : null;
    }

    FluidTank outputTank() {
        return formed ? outputTank : null;
    }

    public boolean isOutputTank(FluidTank tank) {
        return formed && tank != null && tank == outputTank;
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() || !hasFormedPorts() ? null : energy;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == OUTPUT_SIDE && hasFormedPorts() ? OUTPUT_SLOTS : NO_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return formed && slot == OUTPUT_SLOT && side == OUTPUT_SIDE;
    }

    private boolean hasFormedPorts() {
        if (worldObj == null) {
            return false;
        }
        return worldObj.isRemote
                ? (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & RefineryStructure.FORMED) != 0
                : formed;
    }

    @Override
    public String getUnlocalizedInvName() {
        return "container.refinery";
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        String loadedRecipe = tag.getString("ActiveRecipe");
        activeRecipeId = loadedRecipe == null || loadedRecipe.isEmpty() ? null : loadedRecipe;
        RefineryRecipe active = RefineryRecipeRegistry.findById(activeRecipeId);
        progressTotal = active != null ? active.durationTicks() : DEFAULT_PROGRESS_TOTAL;
        activeEnergyPerTick = active != null ? active.energyPerTick() : 0;
        int loadedProgress = Math.max(0, tag.getInteger("Progress"));
        progress = active != null ? Math.min(active.durationTicks() - 1, loadedProgress) : loadedProgress;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        tag.setInteger("Progress", progress);
        if (activeRecipeId != null && !activeRecipeId.isEmpty()) {
            tag.setString("ActiveRecipe", activeRecipeId);
        }
    }
}
