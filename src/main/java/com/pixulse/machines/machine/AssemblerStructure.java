package com.pixulse.machines.machine;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.List;

public final class AssemblerStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "assembler");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    // Vertical 2x2: bottom row CF, top row FF.
    private static final List<List<String>> LAYERS = List.of(List.of("CF"), List.of("FF"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> FRAME_OFFSETS = offsets('F');
    private static MultiblockPattern pattern;

    private AssemblerStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.assemblerController.blockID).described("controller"))
                .where('F', BlockMatcher.blockId(MATEBlocks.basicMachineStructure.blockID)
                        .described("basic_machine_structure"))
                .build());
    }

    public static MultiblockPattern pattern() {
        return pattern;
    }

    public static StructureRotation rotation(int metadata) {
        return ROTATIONS.get(metadata & 3);
    }

    public static EnumFace front(int metadata) {
        return rotation(metadata).rotate(EnumFace.NORTH);
    }

    public static BlockPos findFormedController(IBlockAccess access, int x, int y, int z) {
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : FRAME_OFFSETS) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x();
                int cy = y - delta.y();
                int cz = z - delta.z();
                if (cy < 0 || cy >= 256) {
                    continue;
                }
                if (access instanceof World world && !world.blockExists(cx, cy, cz)) {
                    continue;
                }
                if (access.getBlockId(cx, cy, cz) != MATEBlocks.assemblerController.blockID) {
                    continue;
                }
                int metadata = access.getBlockMetadata(cx, cy, cz);
                if ((metadata & (FORMED | 3)) == (FORMED | rotation.ordinal())) {
                    return new BlockPos(cx, cy, cz);
                }
            }
        }
        return null;
    }

    public static boolean isPartOfFormedAssembler(IBlockAccess access, int x, int y, int z) {
        return findFormedController(access, x, y, z) != null;
    }

    private static List<BlockPos> offsets(char part) {
        List<BlockPos> offsets = new ArrayList<>();
        for (int y = 0; y < LAYERS.size(); y++) {
            var layer = LAYERS.get(y);
            for (int z = 0; z < layer.size(); z++) {
                String row = layer.get(z);
                for (int x = 0; x < row.length(); x++) {
                    if (row.charAt(x) == part) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return List.copyOf(offsets);
    }
}
