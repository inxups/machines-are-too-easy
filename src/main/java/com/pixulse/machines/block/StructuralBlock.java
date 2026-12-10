package com.pixulse.machines.block;

import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.IBlockAccess;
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

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (this != MATEBlocks.powerOutlet || SolidFuelGeneratorStructure.outletFacing(access, x, y, z) < 0)
                && super.hidesAdjacentSide(access, x, y, z, adjacent, side);
    }
}
