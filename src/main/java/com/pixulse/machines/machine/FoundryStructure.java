package com.pixulse.machines.machine;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.List;

public final class FoundryStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "foundry");

    // North-facing rows in world order (west to east), with the front row first.
    private static final List<List<String>> LAYERS = List.of(List.of("FFC", "BBB"), List.of("BBB", "FFF"));
    private static final int ANCHOR_X = LAYERS.get(0).get(0).indexOf('C');
    private static final List<BlockPos> FRAME_OFFSETS = offsets('F');
    private static final List<BlockPos> BRICK_OFFSETS = offsets('B');
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static MultiblockPattern pattern;

    private FoundryStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.foundryController.blockID).described("controller"))
                .where('B', BlockMatcher.blockId(MATEBlocks.refractoryBricks.blockID).described("refractory_bricks"))
                .where('F', BlockMatcher.blockId(MATEBlocks.basicMachineStructure.blockID)
                        .described("basic_machine_structure"))
                .build());
    }

    static MultiblockPattern pattern() {
        return pattern;
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        List<BlockPos> offsets;
        if (part == MATEBlocks.basicMachineStructure) {
            offsets = FRAME_OFFSETS;
        } else if (part == MATEBlocks.refractoryBricks) {
            offsets = BRICK_OFFSETS;
        } else {
            return false;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x();
                int cy = y - delta.y();
                int cz = z - delta.z();
                if (cy >= 0 && cy < 256
                        && (!(access instanceof World world) || world.blockExists(cx, cy, cz))
                        && access.getBlockId(cx, cy, cz) == MATEBlocks.foundryController.blockID) {
                    int metadata = access.getBlockMetadata(cx, cy, cz);
                    if ((metadata & AssemblerStructure.FORMED) != 0 && AssemblerStructure.rotation(metadata) == rotation) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static List<BlockPos> offsets(char symbol) {
        List<BlockPos> result = new ArrayList<>();
        for (int y = 0; y < LAYERS.size(); y++) {
            List<String> layer = LAYERS.get(y);
            for (int z = 0; z < layer.size(); z++) {
                String row = layer.get(z);
                for (int x = 0; x < row.length(); x++) {
                    if (row.charAt(x) == symbol) {
                        result.add(new BlockPos(x - ANCHOR_X, y, z));
                    }
                }
            }
        }
        return List.copyOf(result);
    }
}
