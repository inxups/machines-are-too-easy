package com.pixulse.machines.machine.solidfuelgenerator;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.World;
import net.minecraft.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import com.pixulse.machines.machine.MachinePattern;

public final class SolidFuelGeneratorStructure {
    // Keep the saved TileEntity and multiblock identifier.
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "coal_generator");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    public static final BlockPos OUTLET = new BlockPos(2, 0, 1);
    // Rows run from the furnace door (north) to the power outlet (south).
    public static final List<List<String>> LAYERS = List.of(List.of("CFF", "BFO"), List.of("B.F", "B.F"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> OUTLET_OFFSETS = List.of(OUTLET);
    private static final List<BlockPos> FRAME_OFFSETS = offsets(LAYERS, 'F');
    private static final List<BlockPos> BRICK_OFFSETS = offsets(LAYERS, 'B');
    public static final ResourceLocation OIL_ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "refined_oil_generator");
    public static final BlockPos OIL_TANK = new BlockPos(0, 1, 0);
    // Tank above controller, clearance above outlet.
    public static final List<List<String>> OIL_LAYERS = List.of(List.of("CBF", "FFO"), List.of("TBF", "BF."));
    private static final List<BlockPos> OIL_FRAMES = offsets(OIL_LAYERS, 'F');
    private static final List<BlockPos> OIL_BRICKS = offsets(OIL_LAYERS, 'B');
    private static MultiblockPattern pattern;
    private static MultiblockPattern oilPattern;

    private SolidFuelGeneratorStructure() {
    }

    public static void register() {
        pattern = MachinePattern.of(ID, LAYERS, 'C')
                .block('C', MATEBlocks.generatorController, "controller")
                .frames()
                .block('B', MATEBlocks.refractoryBricks, "refractory_bricks")
                .block('O', MATEBlocks.powerOutlet, "power_outlet")
                .register();
    }

    public static MultiblockPattern pattern() {
        return pattern;
    }

    public static void registerOil() {
        oilPattern = MachinePattern.of(OIL_ID, OIL_LAYERS, 'C')
                .block('C', MATEBlocks.oilGeneratorController, "oil_controller")
                .tank('T', "oil_tank")
                .hint('T', "mate.generator.oil_rate")
                .frames()
                .block('B', MATEBlocks.refractoryBricks, "refractory_bricks")
                .block('O', MATEBlocks.powerOutlet, "power_outlet")
                .register();
    }

    static MultiblockPattern oilPattern() {
        return oilPattern;
    }

    public static boolean isController(int id) {
        return id == MATEBlocks.generatorController.blockID || id == MATEBlocks.oilGeneratorController.blockID;
    }

    public static boolean isOilTank(IBlockAccess access, int x, int y, int z) {
        return controllerMetadata(access, x, y, z, List.of(OIL_TANK), true) >= 0;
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
        return controllerMetadata(access, x, y, z, offsets, false) >= 0
                || controllerMetadata(access, x, y, z, part == 'F' ? OIL_FRAMES : OIL_BRICKS, true) >= 0;
    }

    private static int controllerMetadata(IBlockAccess access, int x, int y, int z, List<BlockPos> offsets) {
        return controllerMetadata(access, x, y, z, offsets, null);
    }

    private static int controllerMetadata(IBlockAccess access, int x, int y, int z, List<BlockPos> offsets, Boolean oilOnly) {
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x(), cy = y - delta.y(), cz = z - delta.z();
                if (access instanceof World world && !world.blockExists(cx, cy, cz)) {
                    continue;
                }
                int id = access.getBlockId(cx, cy, cz);
                if (!isController(id) || (oilOnly != null && oilOnly != (id == MATEBlocks.oilGeneratorController.blockID))) {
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

    private static List<BlockPos> offsets(List<List<String>> layers, char part) {
        List<BlockPos> offsets = new ArrayList<>();
        for (int y = 0; y < layers.size(); y++) {
            var layer = layers.get(y);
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
