package com.pixulse.machines.machine;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.pipe.PipeFluidProvider;
import moddedmite.rustedironcore.api.event.Handlers;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.TileEntity;

public final class FluidTankTile extends TileEntity implements PipeFluidProvider {
    private final FluidTank tank = new FluidTank(16_000, this::markDirty);

    public FluidTank tank() {
        return tank;
    }

    @Override
    public FluidTank getPipeTank(EnumFace side, boolean extract) {
        return tank;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }
}
