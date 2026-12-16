package com.pixulse.machines.machine.gravitic.hatch;

import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;
import net.minecraft.TileEntity;

public final class GraviticEnergyHatchTile extends TileEntity implements RustedEnergyProvider {
    public static final int BUFFER_CAPACITY = 16_384;
    public static final int MAX_RECEIVE = 8192;

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(BUFFER_CAPACITY, MAX_RECEIVE, MAX_RECEIVE, 0, this::markChanged);
    private final RustedEnergyStorage insertOnly = new com.pixulse.machines.machine.energy.VoltageInput(energy.asInsertOnly(), 8192);

    public int drainBuffer(int maxAmount) {
        return energy.extractEnergy(Math.max(0, maxAmount), false);
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() ? null : insertOnly;
    }

    private void markChanged() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        energy.readFromNBT(tag);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        energy.writeToNBT(tag);
    }
}
