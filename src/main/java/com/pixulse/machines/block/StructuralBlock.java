package com.pixulse.machines.block;

import com.pixulse.machines.machine.AssemblerStructure;
import com.pixulse.machines.machine.AssemblerTile;
import com.pixulse.machines.machine.ExtractorStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.Material;
import net.minecraft.StepSound;
import net.minecraft.World;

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
                && (this != MATEBlocks.workBlock || !ExtractorStructure.isFormedPart(access, x, y, z, this))
                && super.hidesAdjacentSide(access, x, y, z, adjacent, side);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (!player.canPlayerEdit(x, y, z, player.getHeldItemStack())) {
            return false;
        }
        if (world.isRemote) {
            if (this == MATEBlocks.basicMachineStructure) {
                return AssemblerStructure.isPartOfFormedAssembler(world, x, y, z)
                        || SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'F');
            }
            if (this == MATEBlocks.refractoryBricks) {
                return SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'B');
            }
            return this == MATEBlocks.powerOutlet && SolidFuelGeneratorStructure.outletFacing(world, x, y, z) >= 0;
        }

        for (var structure : MultiblockTracker.findAt(world, x, y, z)) {
            if (structure.owner() instanceof AssemblerTile assembler && assembler.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof SolidFuelGeneratorTile generator && generator.openGui(player)) {
                return true;
            }
        }
        return false;
    }
}
