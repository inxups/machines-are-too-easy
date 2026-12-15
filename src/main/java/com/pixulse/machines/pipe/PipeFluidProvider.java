package com.pixulse.machines.pipe;

import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.EnumFace;

public interface PipeFluidProvider {
    default boolean acceptsPipeFluid(MATEFluid fluid) {
        return true;
    }

    default int pipeFluidRoom(MATEFluid fluid) {
        return acceptsPipeFluid(fluid) ? Integer.MAX_VALUE : 0;
    }

    FluidStorage getPipeTank(EnumFace side, boolean extract);
}
