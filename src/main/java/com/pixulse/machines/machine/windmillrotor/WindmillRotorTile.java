package com.pixulse.machines.machine.windmillrotor;

import com.pixulse.machines.block.WindmillRotorBlock;
import com.pixulse.machines.pipe.PipeNetworks;
import com.pixulse.machines.register.MATEItems;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.EntityItem;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.TileEntity;

public final class WindmillRotorTile extends TileEntity implements RustedEnergyProvider {
    public static final int MAX_SAILS = 4;
    public static final int ENERGY_PER_SAIL = 32;
    private static final int BONUS_START_Y = 128;
    private static final int MAX_OUTPUT = MAX_SAILS * energyPerSail(255);

    private int sails;
    private long lastOutputTick = Long.MIN_VALUE;
    private int outputThisTick;
    private final RustedEnergyStorage output = new SimpleRustedEnergyStorage(MAX_OUTPUT, 0, MAX_OUTPUT) {
        @Override
        public int getEnergyStored() {
            if (!isOnServer()) {
                return 0;
            }
            int spent = lastOutputTick == worldObj.getTotalWorldTime() ? outputThisTick : 0;
            return Math.max(0, generationRate() - spent);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int extracted = Math.min(Math.max(0, amount), getEnergyStored());
            if (extracted > 0 && !simulate) {
                long tick = worldObj.getTotalWorldTime();
                if (lastOutputTick != tick) {
                    lastOutputTick = tick;
                    outputThisTick = 0;
                }
                outputThisTick += extracted;
            }
            return extracted;
        }
    };

    public int sailCount() {
        return sails;
    }

    private static int energyPerSail(int y) {
        return ENERGY_PER_SAIL + 4 * Math.max(0, y - BONUS_START_Y);
    }

    public int generationRate() {
        return sails * energyPerSail(yCoord);
    }

    public boolean installSail() {
        return sails < MAX_SAILS && setSails(sails + 1);
    }

    public boolean removeSail() {
        return sails > 0 && setSails(sails - 1);
    }

    public void dropSails() {
        if (isOnServer() && sails > 0) {
            ItemStack stack = new ItemStack(MATEItems.woolSail, sails);
            sails = 0;
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, stack));
        }
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return worldObj != null && !isInvalid() && face == outputSide() ? output : null;
    }

    @Override
    public void updateEntity() {
        if (!isOnServer() || output.isEmpty()) {
            return;
        }
        EnumFace side = outputSide();
        if (!PipeNetworks.managesEnergy(worldObj, new BlockPos(xCoord, yCoord, zCoord).offset(side))) {
            RustedEnergy.pushToSide(worldObj, xCoord, yCoord, zCoord, side, output, output.getEnergyStored());
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        sails = Math.max(0, Math.min(MAX_SAILS, tag.getInteger("Sails")));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Sails", sails);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    private boolean setSails(int count) {
        if (!isOnServer()) {
            return false;
        }
        sails = count;
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        return true;
    }

    private EnumFace outputSide() {
        return WindmillRotorBlock.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)).getOpposite();
    }

    private boolean isOnServer() {
        return worldObj != null && !worldObj.isRemote && !isInvalid();
    }
}
