package com.pixulse.machines.pipe;

import com.pixulse.machines.fluid.FluidTank;
import net.minecraft.EnumFace;

public interface PipeFluidProvider {
    FluidTank getPipeTank(EnumFace side, boolean extract);
}
