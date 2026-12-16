package com.pixulse.machines.recipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.Block;

public record ExtractionRecipe(Block input, MATEFluid output, int amount, int durationTicks, int energyPerTick) {
    public static final ExtractionRecipe RUBBER = new ExtractionRecipe(Block.wood, MATEFluid.LIQUID_RUBBER,
            250, 100, 32);

    public int totalEnergy() {
        return durationTicks * energyPerTick;
    }
}
