package com.pixulse.machines.machine.extractor;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.JoinedFluidTanks;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.recipe.ExtractionRecipe;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Set;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;

public final class ExtractorTile extends TileEntity implements MultiblockListener, RustedEnergyProvider {
    private final ActivityLog activities = new ActivityLog(this);
    static final int ENERGY_CAPACITY = 40_000;
    private final SimpleRustedEnergyStorage energy = new SimpleRustedEnergyStorage(ENERGY_CAPACITY, 128, 0, 0,
            this::markDirty);
    private MultiblockHandle<ExtractorTile> handle;
    private boolean requestedFormation;
    private boolean formed;
    private int clientShape = -1;
    private int retryTicks;
    private int progress;
    private int logMetadata = -1;
    private JoinedFluidTanks joinedTank;
    private BlockPos target;
    private Status status = Status.UNFORMED;

    public void interact(EntityPlayer player) {
        if (!(player instanceof ServerPlayer) || !canUseGui(player)) {
            return;
        }
        if (!formed) {
            checkStructure();
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openExtractor(serverPlayer, this);
        activities.inspect(serverPlayer);
        return true;
    }

    boolean canUseGui(EntityPlayer player) {
        return !isInvalid() && worldObj != null && player.worldObj == worldObj
                && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && getDistanceFrom(player.posX, player.posY, player.posZ) <= 64.0D
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    RustedEnergyStorage energyBuffer() {
        return energy;
    }

    int progress() {
        return progress;
    }

    Status status() {
        return status;
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() ? null : energy;
    }

    public JoinedFluidTanks joinedTank() {
        return formed ? joinedTank : null;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & (ExtractorStructure.FORMED | 3);
            if (clientShape != shape) {
                clientShape = shape;
                refreshClientModel();
            }
            return;
        }
        if (!requestedFormation) {
            setVisualState(false);
            return;
        }
        if (!formed && retryTicks-- <= 0) {
            retryTicks = 20;
            checkStructure();
        }
        setVisualState(formed && extract(ExtractionRecipe.RUBBER));
    }

    private boolean extract(ExtractionRecipe recipe) {
        int x = target.x(), y = target.y(), z = target.z();
        boolean targetLoaded = worldObj.blockExists(x, y, z);
        if (!targetLoaded || worldObj.getBlockId(x, y, z) != recipe.input().blockID) {
            progress = 0;
            logMetadata = -1;
            status = targetLoaded ? Status.WAITING_LOG : Status.UNLOADED;
            return false;
        }
        int metadata = worldObj.getBlockMetadata(x, y, z);
        if (logMetadata != metadata) {
            progress = 0;
            logMetadata = metadata;
        }

        if (!joinedTank.isEmpty() && joinedTank.getFluid() != recipe.output()) {
            status = Status.WRONG_FLUID;
            return false;
        }
        if (joinedTank.fill(recipe.output(), recipe.amount(), true) != recipe.amount()) {
            status = Status.TANK_FULL;
            return false;
        }
        if (energy.getEnergyStored() < recipe.energyPerTick()) {
            status = Status.NO_POWER;
            return false;
        }

        if (progress + 1 == recipe.durationTicks()) {
            if (!worldObj.setBlockToAir(x, y, z)) {
                status = Status.LOG_BLOCKED;
                return false;
            }
            joinedTank.fill(recipe.output(), recipe.amount(), false);
            activities.record("latex");
            progress = 0;
            logMetadata = -1;
        } else {
            progress++;
        }
        energy.extractEnergyInternal(recipe.energyPerTick(), false);
        status = Status.RUNNING;
        return true;
    }

    private FluidTank tankAt(BlockPos pos) {
        if (worldObj.blockExists(pos.x(), pos.y(), pos.z())
                && worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof FluidTankTile tile) {
            return tile.tank();
        }
        return null;
    }

    private void checkStructure() {
        BlockPos origin = new BlockPos(xCoord, yCoord, zCoord);
        StructureRotation rotation = ExtractorStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var match = ExtractorStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                rotation.rotate(EnumFace.NORTH));
        if (!match.isSuccess()) {
            var failure = match.failure();
            BlockPos pos = failure.worldPos();
            suspend();
            setVisualState(false);
            boolean withinWorld = pos.y() >= 0 && pos.y() < 256;
            boolean unloaded = withinWorld && failure.unloadedChunk();
            setRequestedFormation(unloaded);
            status = !withinWorld ? Status.HEIGHT_LIMIT : unloaded ? Status.UNLOADED : Status.UNFORMED;
            return;
        }

        for (BlockPos pos : match.positions()) {
            if (MultiblockTracker.findAt(worldObj, pos).stream().anyMatch(other -> other.owner() != this)) {
                suspend();
                setVisualState(false);
                setRequestedFormation(false);
                status = Status.OVERLAP;
                return;
            }
        }
        var tanks = new JoinedFluidTanks(tankAt(origin.add(rotation.rotate(ExtractorStructure.LOWER_TANK))),
                tankAt(origin.add(rotation.rotate(ExtractorStructure.UPPER_TANK))));
        if (!tanks.canJoin()) {
            suspend();
            setVisualState(false);
            setRequestedFormation(false);
            status = Status.TANK_FLUID_MISMATCH;
            return;
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, ExtractorStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        tanks.settle();
        joinedTank = tanks;
        target = origin.add(rotation.rotate(ExtractorStructure.LOG_TARGET));
        formed = true;
        status = Status.WAITING_LOG;
        setRequestedFormation(true);
        setVisualState(false);
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & 3) != (newMeta & 3)) {
            formed = false;
            progress = 0;
            status = Status.UNFORMED;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changedPositions) {
        if (requestedFormation && !formed && !isInvalid()) {
            checkStructure();
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        suspend();
        status = Status.UNLOADED;
        if (chunkX != xCoord >> 4 || chunkZ != zCoord >> 4) {
            setVisualState(false);
        }
    }

    @Override
    public void invalidate() {
        if (worldObj != null && worldObj.isRemote) {
            refreshClientModel();
        }
        suspend();
        super.invalidate();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        requestedFormation = tag.getBoolean("RequestedFormation");
        energy.readFromNBT(tag);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        tag.setBoolean("RequestedFormation", requestedFormation);
        energy.writeToNBT(tag);
    }

    private void suspend() {
        formed = false;
        status = Status.UNFORMED;
        joinedTank = null;
        progress = 0;
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void setRequestedFormation(boolean requested) {
        if (requestedFormation != requested) {
            requestedFormation = requested;
            markDirty();
        }
    }

    private void setVisualState(boolean running) {
        if (worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.extractorController.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & 3) | (formed ? ExtractorStructure.FORMED : 0)
                | (running ? ExtractorStructure.RUNNING : 0);
        if (old != next) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 2);
        }
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 2, yCoord - 1, zCoord - 2,
                xCoord + 2, yCoord + 2, zCoord + 2);
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    public enum Status {
        UNFORMED("unformed"),
        UNLOADED("unloaded"),
        HEIGHT_LIMIT("height_limit"),
        OVERLAP("overlap"),
        TANK_FLUID_MISMATCH("tank_fluid_mismatch"),
        WAITING_LOG("waiting_log"),
        WRONG_FLUID("wrong_fluid"),
        TANK_FULL("tank_full"),
        NO_POWER("no_power"),
        LOG_BLOCKED("log_blocked"),
        RUNNING("running");

        private final String key;

        Status(String key) {
            this.key = "mate.gui.extractor." + key;
        }

        public String translationKey() {
            return key;
        }
    }
}
