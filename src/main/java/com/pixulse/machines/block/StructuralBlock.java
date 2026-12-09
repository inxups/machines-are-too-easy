package com.pixulse.machines.block;

import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.Material;
import net.minecraft.StepSound;

public final class StructuralBlock extends Block {
    public StructuralBlock(int id, Material material, StepSound sound, boolean openFrame) {
        super(id, material, openFrame ? new BlockConstants().setNeverHidesAdjacentFaces() : new BlockConstants());
        if (openFrame) {
            setLightOpacity(0);
        }
        setHardness(2.0F);
        setResistance(6.0F);
        setStepSound(sound);
    }
}
