package com.pixulse.machines.client;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.Block;
import net.minecraft.Icon;

public final class FluidSprites {
    private FluidSprites() {
    }

    public static Icon still(MATEFluid fluid) {
        return switch (fluid) {
            case WATER -> Block.waterStill.getIcon(0, 0);
            case LAVA -> Block.lavaStill.getIcon(0, 0);
            case MILK -> null;
        };
    }
}
