package com.pixulse.machines.block;

import com.pixulse.machines.gravitic.GraviticCollapserStructure;
import com.pixulse.machines.gravitic.GraviticCollapserTile;
import com.pixulse.machines.gravitic.GraviticPylonStructure;
import com.pixulse.machines.gravitic.GraviticPylonTile;
import com.pixulse.machines.gravitic.GraviticTransmitterStructure;
import com.pixulse.machines.gravitic.GraviticTransmitterTile;
import com.pixulse.machines.machine.AssemblerStructure;
import com.pixulse.machines.machine.AssemblerTile;
import com.pixulse.machines.machine.CrusherStructure;
import com.pixulse.machines.machine.CrusherTile;
import com.pixulse.machines.machine.ExtractorStructure;
import com.pixulse.machines.machine.FoundryStructure;
import com.pixulse.machines.machine.KineticFlywheelStructure;
import com.pixulse.machines.machine.KineticFlywheelTile;
import com.pixulse.machines.machine.MachineFrames;
import com.pixulse.machines.machine.RefineryStructure;
import com.pixulse.machines.machine.RefineryTile;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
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
        this(id, material, sound, openFrame, 2.0F, 6.0F);
    }

    public StructuralBlock(int id, Material material, StepSound sound, boolean openFrame,
                           float hardness, float resistance) {
        super(id, material, openFrame ? new BlockConstants().setNeverHidesAdjacentFaces() : new BlockConstants());
        if (openFrame) {
            setLightOpacity(0);
        }
        setHardness(hardness);
        setResistance(resistance);
        setStepSound(sound);
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        if (this == MATEBlocks.graviticCasing || this == MATEBlocks.graviticCoil || this == MATEBlocks.graviticFocalPole) {
            if (GraviticCollapserStructure.shouldHideWhenFormed(access, x, y, z, this)
                    || GraviticPylonStructure.isFormedPart(access, x, y, z, this)
                    || GraviticTransmitterStructure.isFormedPart(access, x, y, z, this)) {
                return false;
            }
        }
        if (this == MATEBlocks.powerOutlet && KineticFlywheelStructure.controllerMetadata(access, x, y, z, this) >= 0) {
            return false;
        }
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
            if (KineticFlywheelStructure.controllerMetadata(world, x, y, z, this) >= 0) {
                return player.getHeldItemStack() == null;
            }
            if (this == MATEBlocks.graviticCasing || this == MATEBlocks.graviticCoil || this == MATEBlocks.graviticFocalPole) {
                return GraviticCollapserStructure.isFormedPart(world, x, y, z, this)
                        || GraviticPylonStructure.isFormedPart(world, x, y, z, this)
                        || GraviticTransmitterStructure.isFormedPart(world, x, y, z, this);
            }
            if (CrusherStructure.isFormedPart(world, x, y, z, this)
                    || RefineryStructure.isFormedPart(world, x, y, z, this)
                    || FoundryStructure.isFormedPart(world, x, y, z, this)) {
                return true;
            }
            if (MachineFrames.isFrame(this)) {
                return AssemblerStructure.isPartOfFormedAssembler(world, x, y, z)
                        || SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'F');
            }
            if (this == MATEBlocks.refractoryBricks) {
                return SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'B');
            }
            return this == MATEBlocks.powerOutlet && SolidFuelGeneratorStructure.outletFacing(world, x, y, z) >= 0;
        }

        for (var structure : MultiblockTracker.findAt(world, x, y, z)) {
            if (structure.owner() instanceof KineticFlywheelTile wheel) {
                return wheel.openGui(player);
            }
            if (structure.owner() instanceof GraviticCollapserTile collapser && collapser.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof GraviticPylonTile pylon && pylon.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof GraviticTransmitterTile transmitter && transmitter.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof RefineryTile refinery && refinery.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof CrusherTile crusher && crusher.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof AssemblerTile assembler && assembler.openGui(player)) {
                return true;
            }
            if (structure.owner() instanceof SolidFuelGeneratorTile generator && generator.openGui(player)) {
                return true;
            }
        }
        if (this == MATEBlocks.graviticCasing || this == MATEBlocks.graviticCoil || this == MATEBlocks.graviticFocalPole) {
            if (GraviticCollapserStructure.activateFormedPart(world, x, y, z, this, player)) {
                return true;
            }
            BlockPos pylonPos = GraviticPylonStructure.findFormedController(world, x, y, z, this);
            if (pylonPos != null
                    && world.getBlockTileEntity(pylonPos.x(), pylonPos.y(), pylonPos.z()) instanceof GraviticPylonTile pylon) {
                pylon.interact(player);
                return pylon.isFormed();
            }
            BlockPos txPos = GraviticTransmitterStructure.findFormedController(world, x, y, z, this);
            if (txPos != null
                    && world.getBlockTileEntity(txPos.x(), txPos.y(), txPos.z()) instanceof GraviticTransmitterTile transmitter) {
                transmitter.interact(player);
                return transmitter.isFormed();
            }
        }
        return false;
    }
}
