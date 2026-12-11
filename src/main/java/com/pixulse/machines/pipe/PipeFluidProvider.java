package com.pixulse.machines.pipe;

import com.pixulse.machines.fluid.FluidStorage;
import net.minecraft.EnumFace;

public interface PipeFluidProvider {
    FluidStorage getPipeTank(EnumFace side, boolean extract);
}
