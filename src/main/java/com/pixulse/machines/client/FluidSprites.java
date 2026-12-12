package com.pixulse.machines.client;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.Block;
import net.minecraft.Icon;

public final class FluidSprites {
    private FluidSprites() {
    }

    public static Icon still(MATEFluid fluid) {
        return switch (fluid) {
            case WATER -> Block.waterStill.getIcon(0, 0);
            case LAVA -> Block.lavaStill.getIcon(0, 0);
            case MILK, LIQUID_RUBBER -> null;
            case REFINED_OIL -> MATEBlocks.refinedOil.still().getIcon(0, 0);
            case OIL -> MATEBlocks.oil.still().getIcon(0, 0);
        };
    }
}
