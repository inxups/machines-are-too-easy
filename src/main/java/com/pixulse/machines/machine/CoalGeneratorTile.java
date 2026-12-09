package com.pixulse.machines.machine;

import com.pixulse.machines.energy.CableTransfer;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Set;

public final class CoalGeneratorTile extends TileEntity implements MultiblockListener {
    private static final int OUTPUT_PER_TICK = 16;
    private static final int TICKS_PER_COAL = 400;
    private static final int FUEL_CAPACITY = 64;

    private final SimpleRustedEnergyStorage buffer =
            new SimpleRustedEnergyStorage(OUTPUT_PER_TICK * 4, 0, OUTPUT_PER_TICK, 0, this::markDirty);
    private final RustedEnergyStorage output = new SimpleRustedEnergyStorage(
            buffer.getMaxEnergyStored(), 0, OUTPUT_PER_TICK) {
        @Override
        public int getEnergyStored() {
            return formed ? buffer.getEnergyStored() : 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                return 0;
            }
            long tick = worldObj.getTotalWorldTime();
            int remaining = lastOutputTick == tick ? OUTPUT_PER_TICK - outputThisTick : OUTPUT_PER_TICK;
            int extracted = buffer.extractEnergy(Math.min(amount, remaining), simulate);
            if (!simulate && extracted > 0) {
                outputThisTick = OUTPUT_PER_TICK - remaining + extracted;
                lastOutputTick = tick;
            }
            return extracted;
        }
    };
    private MultiblockHandle<CoalGeneratorTile> handle;
    private boolean requestedFormation;
    private boolean formed;
    private int fuel;
    private int burnTicks;
    private int retryTicks;
    private long lastOutputTick = Long.MIN_VALUE;
    private int outputThisTick;
    private int clientShape;
    private int clientRunTicks;

    public void interact(EntityPlayer player, ItemStack held) {
        if (held == null) {
            if (!formed) {
                checkStructure(player);
            } else {
                tell(player, "status", fuel, buffer.getEnergyStored(), burnTicks);
            }
            return;
        }
        if (!formed) {
            tell(player, "needs_formation");
            return;
        }
        int accepted = Math.min(FUEL_CAPACITY - fuel, player.isSneaking() ? held.stackSize : 1);
        if (accepted <= 0) {
            tell(player, "fuel_full");
            return;
        }
        fuel += accepted;
        if (!player.inCreativeMode()) {
            player.inventory.decrStackSize(player.inventory.currentItem, accepted);
        }
        markDirty();
        tell(player, "fuel_added", accepted, fuel);
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            clientRunTicks = (metadata & CoalGeneratorStructure.RUNNING) != 0 ? (clientRunTicks + 1) % 24 : 0;
            int shape = metadata & (CoalGeneratorStructure.FORMED | 3);
            if (clientShape != shape) {
                clientShape = shape;
                refreshClientModel();
            }
            return;
        }
        if (!formed && requestedFormation && retryTicks-- <= 0) {
            retryTicks = 20;
            checkStructure(null);
        }
        if (!formed) {
            setVisualState(false);
            return;
        }

        boolean generating = false;
        if (buffer.getEnergyStored() <= buffer.getMaxEnergyStored() - OUTPUT_PER_TICK) {
            if (burnTicks == 0 && fuel > 0) {
                fuel--;
                burnTicks = TICKS_PER_COAL;
            }
            if (burnTicks > 0) {
                burnTicks--;
                buffer.receiveEnergyInternal(OUTPUT_PER_TICK, false);
                generating = true;
            }
        }
        var rotation = CoalGeneratorStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var offset = rotation.rotate(CoalGeneratorStructure.OUTLET);
        var outlet = new BlockPos(xCoord + offset.x(), yCoord, zCoord + offset.z());
        CableTransfer.push(worldObj, outlet, rotation.rotate(EnumFace.SOUTH), output, OUTPUT_PER_TICK);
        setVisualState(generating || lastOutputTick == worldObj.getTotalWorldTime());
    }

    private void checkStructure(EntityPlayer player) {
        var match = CoalGeneratorStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                CoalGeneratorStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
        if (!match.isSuccess()) {
            var failure = match.failure();
            if (!failure.unloadedChunk() || failure.worldPos().y() >= 256 || failure.worldPos().y() < 0) {
                disassemble();
            }
            if (player != null) {
                var pos = failure.worldPos();
                if (pos.y() < 0 || pos.y() >= 256) {
                    tell(player, "height_limit", pos.y());
                } else if (failure.unloadedChunk()) {
                    tell(player, "unloaded", pos.x(), pos.y(), pos.z());
                } else {
                    var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                            "mate.generator.mismatch", pos.x(), pos.y(), pos.z());
                    message.addKey("mate.generator.part." + failure.expected());
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendChatToPlayer(message);
                    }
                }
            }
            return;
        }

        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos, CoalGeneratorTile.class)) {
                if (other.owner() != this && other.owner().requestedFormation) {
                    disassemble();
                    if (player != null) {
                        tell(player, "overlap");
                    }
                    return;
                }
            }
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, CoalGeneratorStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        requestedFormation = true;
        formed = true;
        markDirty();
        setVisualState(false);
        if (player != null) {
            tell(player, "formed");
        }
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & 3) != (newMeta & 3))) {
            formed = false;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changedPositions) {
        if (requestedFormation && !formed && !isInvalid()) {
            checkStructure(null);
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        formed = false;
        if (chunkX == xCoord >> 4 && chunkZ == zCoord >> 4) {
            untrack();
        } else {
            setVisualState(false);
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

    private void disassemble() {
        requestedFormation = false;
        formed = false;
        untrack();
        markDirty();
        setVisualState(false);
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void setVisualState(boolean running) {
        if (worldObj.getBlock(xCoord, yCoord, zCoord) != MATEBlocks.generatorController) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & 3) | (formed ? CoalGeneratorStructure.FORMED : 0)
                | (running ? CoalGeneratorStructure.RUNNING : 0);
        if (old != next) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 2);
        }
    }

    public static RustedEnergyStorage findOutletStorage(World world, int x, int y, int z, Block block,
                                                        int metadata, TileEntity tile, EnumFace side) {
        if (world.isRemote || side == null || side.isTopOrBottom()) {
            return null;
        }
        var rotation = StructureRotation.fromHorizontalFace(side.getOpposite());
        var offset = rotation.rotate(CoalGeneratorStructure.OUTLET);
        int cx = x - offset.x(), cz = z - offset.z();
        if (!world.blockExists(cx, y, cz) || world.getBlock(cx, y, cz) != MATEBlocks.generatorController
                || !(world.getBlockTileEntity(cx, y, cz) instanceof CoalGeneratorTile owner)
                || !owner.formed || owner.isInvalid()
                || CoalGeneratorStructure.rotation(world.getBlockMetadata(cx, y, cz)) != rotation) {
            return null;
        }
        return owner.output;
    }

    public double clientAnimationTime(float partialTick) {
        return (clientRunTicks + partialTick) / 20.0;
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 3, yCoord, zCoord - 3, xCoord + 3, yCoord + 1, zCoord + 3);
    }

    public void dropFuel() {
        while (fuel > 0) {
            int count = Math.min(fuel, Item.coal.getItemStackLimit(0, 0));
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5,
                    new ItemStack(Item.coal, count, 0)));
            fuel -= count;
        }
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private static void tell(EntityPlayer player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.generator." + key, args));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("FormationRequested", requestedFormation);
        tag.setInteger("Coal", fuel);
        tag.setInteger("BurnTicks", burnTicks);
        buffer.writeToNBT(tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        requestedFormation = tag.getBoolean("FormationRequested");
        fuel = Math.max(0, Math.min(FUEL_CAPACITY, tag.getInteger("Coal")));
        burnTicks = Math.max(0, Math.min(TICKS_PER_COAL, tag.getInteger("BurnTicks")));
        buffer.readFromNBT(tag);
    }
}
