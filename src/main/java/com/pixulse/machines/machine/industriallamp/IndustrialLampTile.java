package com.pixulse.machines.machine.industriallamp;

import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import net.minecraft.EnumFace;
import net.minecraft.TileEntity;

public final class IndustrialLampTile extends TileEntity implements RustedEnergyProvider {
    private static final int DEMAND = 16;
    private final RustedEnergyStorage input = new SimpleRustedEnergyStorage(DEMAND, DEMAND, 0) {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (amount < DEMAND || worldObj == null || worldObj.isRemote || isInvalid()
                    || lastPowered == worldObj.getTotalWorldTime()) {
                return 0;
            }
            if (!simulate) {
                lastPowered = worldObj.getTotalWorldTime();
            }
            return DEMAND;
        }

        @Override
        public int getEnergyStored() {
            return 0;
        }
    };
    private long lastPowered = Long.MIN_VALUE;

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() ? null : input;
    }

    @Override
    public void updateEntity() {
        if (worldObj != null && !worldObj.isRemote) {
            boolean lit = lastPowered >= worldObj.getTotalWorldTime() - 1;
            var desired = lit ? MATEBlocks.industrialLampLit : MATEBlocks.industrialLamp;
            if (worldObj.getBlock(xCoord, yCoord, zCoord) != desired
                    && worldObj.setBlock(xCoord, yCoord, zCoord, desired.blockID, 0, 3)
                    && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) instanceof IndustrialLampTile replacement) {
                replacement.lastPowered = lastPowered;
            }
        }
    }
}
