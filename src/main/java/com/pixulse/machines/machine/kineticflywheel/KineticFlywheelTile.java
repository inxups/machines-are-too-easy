package com.pixulse.machines.machine.kineticflywheel;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.machine.energy.StoragePort;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.pipe.PipeNetworks;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ServerPlayer;
import net.minecraft.World;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.TileEntity;

import java.util.Set;

import static com.pixulse.machines.machine.kineticflywheel.KineticFlywheelStructure.*;

public final class KineticFlywheelTile extends TileEntity implements MultiblockListener {
    private final ActivityLog activities = new ActivityLog(this);
    public static final int CAPACITY = 1_024_000;
    public static final int RATE = 4_096;
    public static final int MAX_RPM = 120;
    private MultiblockHandle<KineticFlywheelTile> handle;
    private boolean formed;
    private boolean requested;
    private int retryTicks;
    private int clientShape = -1;
    private StructureRotation facing = StructureRotation.NONE;
    private final Port input = new Port(true);
    private final Port output = new Port(false);
    private int energy;
    private int idleTicks;
    private int lastSynced;
    private double turns;

    public int energy() { return energy; }
    public int inputRate() { return input.lastRate(); }
    public int outputRate() { return output.lastRate(); }

    public int capacity() { return CAPACITY; }
    public int rate() { return RATE; }
    public boolean formed() { return formed; }

    static double speed(int energy, int capacity) {
        return MAX_RPM * Math.sqrt((double) energy / capacity);
    }

    public double turns(float partialTick) {
        return turns + speed(energy, capacity()) * partialTick / 1200.0;
    }

    static int lossRate(int energy, int capacity, int inputRate) {
        if (energy <= 0 || inputRate > 0) return 0;
        return 32 * Math.min(4, 1 + energy * 4 / capacity);
    }

    public void interact(EntityPlayer player) {
        if (!(player instanceof ServerPlayer server) || !canAccess(player)) return;
        if (!formed && !assemble(server)) return;
        openGui(player);
    }

    private boolean canAccess(EntityPlayer player) {
        return !isInvalid() && player.worldObj == worldObj && player.getHeldItemStack() == null
                && player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64
                && player.canPlayerEdit(xCoord, yCoord, zCoord, null);
    }

    public boolean openGui(EntityPlayer player) {
        if (!formed || !(player instanceof ServerPlayer server) || !canAccess(player)) return false;
        activities.inspect(server);
        MATENetwork.openKineticFlywheel(server, this);
        return true;
    }

    private boolean assemble(ServerPlayer player) {
        retryTicks = 20;
        facing = rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var match = pattern.match(worldObj, xCoord, yCoord, zCoord, facing.rotate(EnumFace.NORTH));
        if (!match.isSuccess()) {
            var failure = match.failure();
            BlockPos pos = failure.worldPos();
            boolean unloaded = failure.unloadedChunk() && pos.y() >= 0 && pos.y() < 256;
            if (player != null) {
                player.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                        unloaded ? "mate.flywheel.unloaded" : "mate.flywheel.mismatch", pos.x(), pos.y(), pos.z()));
            }
            suspend(!unloaded);
            return false;
        }
        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos)) {
                if (other.owner() != this) {
                    if (player != null) player.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("mate.flywheel.overlap"));
                    suspend(true);
                    return false;
                }
            }
        }
        untrack();
        handle = MultiblockTracker.register(worldObj, this, ID, match, this);
        requested = formed = true;
        refreshStructure();
        return true;
    }

    private BlockPos at(BlockPos local) {
        var offset = facing.rotate(local);
        return new BlockPos(xCoord + offset.x(), yCoord + offset.y(), zCoord + offset.z());
    }

    private void refreshStructure() {
        if (worldObj.getBlockId(xCoord, yCoord, zCoord) == MATEBlocks.kineticFlywheel.blockID) {
            int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            int next = (old & 3) | (formed ? FORMED : 0);
            if (old != next) worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 3);
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
        PipeNetworks.changed(worldObj, at(INLET));
        PipeNetworks.changed(worldObj, at(OUTLET));
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void suspend(boolean broken) {
        formed = false;
        untrack();
        if (broken && requested) {
            requested = false;
            energy = idleTicks = 0;
        }
        refreshStructure();
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldId, int oldMeta, int newId, int newMeta) {
        if (oldId != newId || (oldId == MATEBlocks.kineticFlywheel.blockID && ((oldMeta ^ newMeta) & 3) != 0)) {
            // Close even cached ports immediately. Defer metadata changes until the tracker finishes dispatch.
            formed = requested = false;
            energy = idleTicks = 0;
            world.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changed) {
        if (structure == handle && !formed && !isInvalid()) suspend(true);
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        if (chunkX == (xCoord >> 4) && chunkZ == (zCoord >> 4)) {
            formed = false;
            untrack();
        } else {
            suspend(false);
        }
    }

    @Override
    public void invalidate() {
        if (worldObj != null && worldObj.isRemote) refreshClientModel();
        formed = false;
        untrack();
        super.invalidate();
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 3, yCoord - 1, zCoord - 3,
                xCoord + 3, yCoord + 3, zCoord + 3);
    }

    public static RustedEnergyStorage findPort(World world, int x, int y, int z, Block block,
                                                int metadata, TileEntity tile, EnumFace side) {
        if (world.isRemote || side == null || side.isTopOrBottom()) return null;
        boolean inlet = block == MATEBlocks.powerInlet;
        if (!inlet && block != MATEBlocks.powerOutlet) return null;
        var direction = StructureRotation.fromHorizontalFace(inlet ? side.getOpposite() : side);
        var delta = direction.rotate(inlet ? INLET : OUTLET);
        int cx = x - delta.x(), cz = z - delta.z();
        if (!world.blockExists(cx, y, cz) || world.getBlockId(cx, y, cz) != MATEBlocks.kineticFlywheel.blockID
                || !(world.getBlockTileEntity(cx, y, cz) instanceof KineticFlywheelTile wheel)
                || !wheel.formed || wheel.isInvalid() || wheel.facing != direction) return null;
        return inlet ? wheel.input : wheel.output;
    }

    private final class Port implements StoragePort {
        @Override public Object bank() { return KineticFlywheelTile.this; }
        private final boolean receiving;
        private long tick = Long.MIN_VALUE;
        private int moved;
        private int previous;

        Port(boolean receiving) { this.receiving = receiving; }

        @Override public int getEnergyStored() { return energy; }
        @Override public int getMaxEnergyStored() { return CAPACITY; }
        @Override public boolean canReceive() { return receiving; }
        @Override public boolean canExtract() { return !receiving; }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return receiving ? transfer(amount, simulate) : 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return receiving ? 0 : transfer(amount, simulate);
        }

        int lastRate() {
            long now = worldObj.getTotalWorldTime();
            return tick == now ? previous : tick == now - 1 ? moved : 0;
        }

        private int transfer(int request, boolean simulate) {
            if (!formed || request <= 0 || worldObj == null || worldObj.isRemote || isInvalid()) return 0;
            long now = worldObj.getTotalWorldTime();
            int remaining = tick == now ? rate() - moved : rate();
            int amount = Math.min(Math.min(request, remaining), receiving ? capacity() - energy : energy);
            if (simulate || amount == 0) return amount;
            if (tick != now) {
                previous = tick == now - 1 ? moved : 0;
                tick = now;
                moved = 0;
            }
            moved += amount;
            energy += receiving ? amount : -amount;
            if (!receiving) activities.record("flywheel");
            if (receiving || energy == 0) idleTicks = 0;
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, KineticFlywheelTile.this);
            return amount;
        }
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || isInvalid()) return;
        if (worldObj.isRemote) {
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            if (shape != clientShape) {
                clientShape = shape;
                refreshClientModel();
            }
            if ((shape & FORMED) != 0) turns = turns(1) % 1.0;
            return;
        }
        if (!formed && requested && retryTicks-- <= 0) assemble(null);
        if (!formed) return;
        long now = worldObj.getTotalWorldTime();
        if (energy > 0 && input.tick != now && ++idleTicks >= 20) {
            idleTicks = 0;
            energy = Math.max(0, energy - lossRate(energy, capacity(), inputRate()));
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
        if (energy > 0) {
            BlockPos outlet = at(OUTLET);
            EnumFace side = facing.rotate(EnumFace.NORTH);
            if (!PipeNetworks.managesEnergy(worldObj, outlet.offset(side))) {
                RustedEnergy.pushToSide(worldObj, outlet.x(), outlet.y(), outlet.z(), side, output, rate());
            }
        }
        if (energy != lastSynced && (energy == 0 || lastSynced == 0 || (now + xCoord + zCoord) % 5 == 0)) {
            lastSynced = energy;
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        requested = tag.getBoolean("FormationRequested");
        energy = Math.max(0, Math.min(capacity(), tag.getInteger("FlywheelEnergy")));
        lastSynced = energy;
        idleTicks = Math.max(0, Math.min(19, tag.getInteger("IdleTicks")));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        tag.setBoolean("FormationRequested", requested);
        tag.setInteger("FlywheelEnergy", energy);
        tag.setInteger("IdleTicks", idleTicks);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }
}
