package com.pixulse.machines.machine;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.List;

public final class ExtractorStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "extractor");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    static final BlockPos LOWER_TANK = new BlockPos(-1, 0, 0);
    static final BlockPos UPPER_TANK = new BlockPos(-1, 1, 0);
    static final BlockPos LOG_TARGET = new BlockPos(1, 0, -1);
    public static final List<List<String>> LAYERS = List.of(List.of("TCW"), List.of("TFF"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> TANK_OFFSETS = List.of(LOWER_TANK, UPPER_TANK);
    private static final List<BlockPos> FRAME_OFFSETS = List.of(new BlockPos(0, 1, 0), new BlockPos(1, 1, 0));
    private static final List<BlockPos> WORK_OFFSETS = List.of(new BlockPos(1, 0, 0));
    private static MultiblockPattern pattern;

    private ExtractorStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.extractorController.blockID).described("controller"))
                .where('W', BlockMatcher.blockId(MATEBlocks.workBlock.blockID).described("work_block"))
                .where('F', MachineFrames.uniformMatcher())
                .where('T', BlockMatcher.blockId(MATEBlocks.kineticMithrilFluidTank.blockID)
                        .and(BlockMatcher.tileEntity(FluidTankTile.class)).described("tank"))
                .build());
    }

    static MultiblockPattern pattern() {
        return pattern;
    }

    public static StructureRotation rotation(int metadata) {
        return ROTATIONS.get(metadata & 3);
    }

    public static EnumFace front(int metadata) {
        return rotation(metadata).rotate(EnumFace.NORTH);
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        return findFormedController(access, x, y, z, part) != null;
    }

    public static BlockPos findFormedController(IBlockAccess access, int x, int y, int z, Block part) {
        List<BlockPos> offsets;
        if (MachineFrames.isFrame(part)) {
            offsets = FRAME_OFFSETS;
        } else if (part == MATEBlocks.workBlock) {
            offsets = WORK_OFFSETS;
        } else if (part == MATEBlocks.kineticMithrilFluidTank) {
            offsets = TANK_OFFSETS;
        } else {
            return null;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x(), cy = y - delta.y(), cz = z - delta.z();
                if (cy < 0 || cy >= 256 || access instanceof World world && !world.blockExists(cx, cy, cz)) {
                    continue;
                }
                if (access.getBlockId(cx, cy, cz) == MATEBlocks.extractorController.blockID
                        && (access.getBlockMetadata(cx, cy, cz) & (FORMED | 3)) == (FORMED | rotation.ordinal())) {
                    return new BlockPos(cx, cy, cz);
                }
            }
        }
        return null;
    }
}
