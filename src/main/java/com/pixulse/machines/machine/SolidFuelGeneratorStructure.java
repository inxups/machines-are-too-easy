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
import net.minecraft.World;
import net.minecraft.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class SolidFuelGeneratorStructure {
    // Keep the saved TileEntity and multiblock identifier.
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "coal_generator");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    public static final BlockPos OUTLET = new BlockPos(2, 0, 1);
    // Rows run from the furnace door (north) to the power outlet (south).
    private static final List<List<String>> LAYERS = List.of(List.of("CFF", "BFO"), List.of("B.F", "B.F"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> OUTLET_OFFSETS = List.of(OUTLET);
    private static final List<BlockPos> FRAME_OFFSETS = offsets('F');
    private static final List<BlockPos> BRICK_OFFSETS = offsets('B');
    private static MultiblockPattern pattern;

    private SolidFuelGeneratorStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.generatorController.blockID).described("controller"))
                .where('F', BlockMatcher.blockId(MATEBlocks.basicMachineStructure.blockID).described("basic_machine_structure"))
                .where('B', BlockMatcher.blockId(MATEBlocks.refractoryBricks.blockID).described("refractory_bricks"))
                .where('O', BlockMatcher.blockId(MATEBlocks.powerOutlet.blockID).described("power_outlet"))
                .where('.', BlockMatcher.air().described("air"))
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

    public static int outletFacing(IBlockAccess access, int x, int y, int z) {
        return controllerMetadata(access, x, y, z, OUTLET_OFFSETS);
    }

    public static boolean isPartOfFormedGenerator(IBlockAccess access, int x, int y, int z, char part) {
        List<BlockPos> offsets = switch (part) {
            case 'F' -> FRAME_OFFSETS;
            case 'B' -> BRICK_OFFSETS;
            default -> throw new IllegalArgumentException("Unknown generator part: " + part);
        };
        return controllerMetadata(access, x, y, z, offsets) >= 0;
    }

    private static int controllerMetadata(IBlockAccess access, int x, int y, int z, List<BlockPos> offsets) {
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x(), cy = y - delta.y(), cz = z - delta.z();
                if (access instanceof World world && !world.blockExists(cx, cy, cz)) {
                    continue;
                }
                if (access.getBlockId(cx, cy, cz) != MATEBlocks.generatorController.blockID) {
                    continue;
                }
                int metadata = access.getBlockMetadata(cx, cy, cz);
                if ((metadata & (FORMED | 3)) == (FORMED | rotation.ordinal())) {
                    return metadata;
                }
            }
        }
        return -1;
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
