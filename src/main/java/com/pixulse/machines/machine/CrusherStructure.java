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

public final class CrusherStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "crusher");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    static final int FACING_MASK = 3;
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> BASIC_FRAME_OFFSETS = List.of(new BlockPos(-1, 0, 0), new BlockPos(-1, 1, 0));
    private static final List<BlockPos> ADVANCED_FRAME_OFFSETS = List.of(new BlockPos(0, 1, 0));
    private static MultiblockPattern pattern;

    private CrusherStructure() {
    }

    public static void register() {
        pattern = Multiblocks.registerPattern(ID, MultiblockPattern.builder()
                .layer("FC")
                .layer("FA")
                .anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.crusher.blockID).described("crusher_controller"))
                .where('A', BlockMatcher.blockId(MATEBlocks.advancedMachineFrame.blockID)
                        .described("advanced_machine_frame"))
                .where('F', BlockMatcher.blockId(MATEBlocks.basicMachineStructure.blockID)
                        .described("basic_machine_structure"))
                .build());
    }

    static MultiblockPattern pattern() {
        return pattern;
    }

    public static StructureRotation rotation(int metadata) {
        return ROTATIONS.get(metadata & FACING_MASK);
    }

    public static EnumFace front(int metadata) {
        return rotation(metadata).rotate(EnumFace.NORTH);
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        List<BlockPos> offsets;
        if (part == MATEBlocks.basicMachineStructure) {
            offsets = BASIC_FRAME_OFFSETS;
        } else if (part == MATEBlocks.advancedMachineFrame) {
            offsets = ADVANCED_FRAME_OFFSETS;
        } else {
            return false;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x(), cy = y - delta.y(), cz = z - delta.z();
                if (cy < 0 || cy >= 256 || (access instanceof World world && !world.blockExists(cx, cy, cz))) {
                    continue;
                }
                if (access.getBlockId(cx, cy, cz) == MATEBlocks.crusher.blockID
                        && (access.getBlockMetadata(cx, cy, cz) & (FORMED | FACING_MASK))
                        == (FORMED | rotation.ordinal())) {
                    return true;
                }
            }
        }
        return false;
    }
}
