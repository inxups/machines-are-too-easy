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
    public static final List<List<String>> LAYERS = List.of(List.of("FC"), List.of("FF"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> FRAME_OFFSETS = List.of(
            new BlockPos(-1, 0, 0), new BlockPos(-1, 1, 0), new BlockPos(0, 1, 0));
    private static MultiblockPattern pattern;

    private CrusherStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.crusher.blockID).described("crusher_controller"))
                .where('F', MachineFrames.uniformMatcher())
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
        if (!MachineFrames.isFrame(part)) {
            return false;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : FRAME_OFFSETS) {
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
