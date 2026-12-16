package com.pixulse.machines.machine.refinedoilgenerator;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;

public final class RefinedOilGeneratorTile extends SolidFuelGeneratorTile {
    public static final int RATE = 512;
    public static final int OIL_PER_TICK = 1;

    public RefinedOilGeneratorTile() {
        super(RATE);
    }

    public static boolean accepts(MATEFluid fuel) {
        return fuel == MATEFluid.REFINED_OIL || fuel == MATEFluid.DIESEL
                || fuel == MATEFluid.KEROSENE || fuel == MATEFluid.ETHANOL;
    }

    public FluidTank fuelTank() {
        if (worldObj == null) return null;
        var rotation = SolidFuelGeneratorStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var offset = rotation.rotate(SolidFuelGeneratorStructure.OIL_TANK);
        int x = xCoord + offset.x(), y = yCoord + offset.y(), z = zCoord + offset.z();
        if (!worldObj.blockExists(x, y, z)
                || !(worldObj.getBlockTileEntity(x, y, z) instanceof FluidTankTile tank)
                || tank.isInvalid()) return null;
        return tank.tank();
    }

    @Override
    protected boolean generate(int space) {
        if (space < RATE) return false;
        FluidTank tank = fuelTank();
        if (tank == null || !accepts(tank.getFluid())) {
            return false;
        }
        int cost = tank.getFluid() == MATEFluid.ETHANOL ? 2 : OIL_PER_TICK;
        if (tank.getAmount() < cost) return false;
        if (buffer.receiveEnergyInternal(RATE, true) != RATE) return false;
        MATEFluid fuel = tank.getFluid();
        tank.drain(cost, false);
        if (buffer.receiveEnergyInternal(RATE, false) != RATE) return false;
        if (fuel == MATEFluid.DIESEL) activities.record("diesel");
        if (fuel == MATEFluid.REFINED_OIL) activities.record("oil_power");
        return true;
    }
}
