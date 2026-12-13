package com.pixulse.machines.machine.gravitic.hatch;

import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.pipe.PipeFluidProvider;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.TileEntity;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;

public final class GraviticFluidHatchTile extends TileEntity implements PipeFluidProvider {
    public static final int CAPACITY = 16_000;

    private final FluidTank tank = new FluidTank(CAPACITY, this::markChanged);

    public FluidTank tank() {
        return tank;
    }

    @Override
    public FluidStorage getPipeTank(EnumFace side, boolean extract) {
        return tank;
    }

    @Override
    public boolean acceptsPipeFluid(MATEFluid fluid) {
        if (fluid == null || worldObj == null || worldObj.isRemote) {
            return fluid != null;
        }
        if (!tank.isEmpty() && tank.getFluid() != fluid) {
            return false;
        }
        for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
            if (structure.owner() instanceof GraviticCollapserTile collapser) {
                return collapser.acceptsDampingFluid(fluid);
            }
        }
        return true;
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

    private void markChanged() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }
}
