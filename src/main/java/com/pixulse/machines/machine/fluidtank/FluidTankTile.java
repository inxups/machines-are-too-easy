package com.pixulse.machines.machine.fluidtank;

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
import com.pixulse.machines.machine.extractor.ExtractorTile;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;
import com.pixulse.machines.machine.refinery.RefineryTile;

public final class FluidTankTile extends TileEntity implements PipeFluidProvider {
    public static final int CAPACITY = 16_000;
    private final FluidTank tank = new FluidTank(CAPACITY, this::markDirty);

    public FluidTank tank() {
        return tank;
    }

    @Override
    public FluidStorage getPipeTank(EnumFace side, boolean extract) {
        if (!extract && isRefineryOutputTank()) {
            return null;
        }
        return storage();
    }

    public boolean isGeneratorTank() {
        if (worldObj == null || worldObj.isRemote) return false;
        for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
            if (structure.owner() instanceof RefinedOilGeneratorTile generator && generator.fuelTank() == tank) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean acceptsPipeFluid(MATEFluid fluid) {
        if (worldObj != null && !worldObj.isRemote) {
            for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
                if (structure.owner() instanceof AssemblerTile owner && !owner.acceptsFeed(tank, fluid)) return false;
            }
        }
        return RefinedOilGeneratorTile.accepts(fluid) || !isGeneratorTank();
    }

    @Override
    public int pipeFluidRoom(MATEFluid fluid) {
        int room = Integer.MAX_VALUE;
        if (worldObj != null && !worldObj.isRemote) {
            for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
                if (structure.owner() instanceof AssemblerTile owner)
                    room = Math.min(room, owner.secondaryRoom(tank, fluid));
            }
        }
        return RefinedOilGeneratorTile.accepts(fluid) || !isGeneratorTank() ? room : 0;
    }

    public boolean isRefineryOutputTank() {
        if (worldObj != null && !worldObj.isRemote) {
            for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
                if (structure.owner() instanceof AssemblerTile owner && owner.productTank(tank)) return true;
                if (structure.owner() instanceof RefineryTile refinery && refinery.isOutputTank(tank)) {
                    return true;
                }
            }
        }
        return false;
    }

    public FluidStorage storage() {
        ExtractorTile extractor = formedExtractor();
        return extractor == null ? tank : extractor.joinedTank();
    }

    public ExtractorTile formedExtractor() {
        if (worldObj != null && !worldObj.isRemote) {
            for (var structure : MultiblockTracker.findAt(worldObj, xCoord, yCoord, zCoord)) {
                if (structure.owner() instanceof ExtractorTile extractor && extractor.joinedTank() != null) {
                    return extractor;
                }
            }
        }
        return null;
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
