package com.pixulse.machines.machine;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.recipe.RefineryRecipe;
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

public final class RefineryTile extends SingleInputMachineTile implements RustedEnergyProvider, MultiblockListener {
    public static final int OUTPUT_SLOT = 0;
    private static final RefineryRecipe RECIPE = RefineryRecipe.OIL_TO_RAW_PLASTIC;
    private static final int ENERGY_CAPACITY = 10_000;
    private static final int MAX_RECEIVE = 32;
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
    private int progress;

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
        if (inputTank.getFluid() != RECIPE.input() || inputTank.getAmount() < RECIPE.inputAmount()
                || energy.getEnergyStored() < RECIPE.energyPerTick()) {
            return false;
        }

        ItemStack output = getStackInSlot(OUTPUT_SLOT);
        if (output != null && (output.getItem() != RECIPE.outputItem()
                || output.getItemSubtype() != 0 || output.hasTagCompound()
                || output.stackSize > Math.min(getInventoryStackLimit(), output.getMaxStackSize()) - RECIPE.outputCount())) {
            return false;
        }

        energy.extractEnergyInternal(RECIPE.energyPerTick(), false);
        if (++progress >= RECIPE.durationTicks()) {
            progress = 0;
            inputTank.drain(RECIPE.inputAmount(), false);
            if (output == null) {
                setInventorySlotContents(OUTPUT_SLOT, RECIPE.output());
            } else {
                output.stackSize += RECIPE.outputCount();
                onInventoryChanged();
            }
        }
        return true;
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
            return structureMessage(key, pos, RefineryStructure.expectedBlock(failure.localPos()));
        }
        for (BlockPos pos : match.positions()) {
            if (MultiblockTracker.findAt(worldObj, pos).stream().anyMatch(other -> other.owner() != this)) {
                suspend();
                setFormationRequested(false);
                Block block = Block.blocksList[worldObj.getBlockId(pos.x(), pos.y(), pos.z())];
                return structureMessage("mate.refinery.overlap", pos, block);
            }
        }
        BlockPos tankPos = new BlockPos(xCoord, yCoord, zCoord)
                .add(RefineryStructure.rotation(metadata).rotate(RefineryStructure.INPUT_TANK));
        if (!(worldObj.getBlockTileEntity(tankPos.x(), tankPos.y(), tankPos.z()) instanceof FluidTankTile tankTile)) {
            suspend();
            setFormationRequested(false);
            return structureMessage("mate.refinery.structure", tankPos, MATEBlocks.kineticMithrilFluidTank);
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, RefineryStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        setFormationRequested(true);
        inputTank = tankTile.tank();
        formed = true;
        updateVisualState(false);
        return null;
    }

    private static ChatMessageComponent structureMessage(String key, BlockPos pos, Block block) {
        return ChatMessageComponent.createFromTranslationWithSubstitutions(key, pos.toShortString(),
                ChatMessageComponent.createFromTranslationKey(block.getUnlocalizedName() + ".name"));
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

    FluidTank inputTank() {
        return formed ? inputTank : null;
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
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        progress = Math.max(0, Math.min(RECIPE.durationTicks() - 1, tag.getInteger("Progress")));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        tag.setInteger("Progress", progress);
    }
}
