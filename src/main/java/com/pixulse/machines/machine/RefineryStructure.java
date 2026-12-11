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

import java.util.ArrayList;
import java.util.List;

public final class RefineryStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "refinery");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    static final int FACING_MASK = 3;

    // North-facing template in world coordinates (west to east), bottom to top.
    // A player facing the controller reads each row in reverse.
    private static final List<List<String>> LAYERS = List.of(
            List.of("TC", "OF"),
            List.of("FA", "AF"),
            List.of("AA", "FF"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final int ANCHOR_X = LAYERS.get(0).get(0).indexOf('C');
    private static final List<BlockPos> BASIC_OFFSETS = offsets('F');
    private static final List<BlockPos> ADVANCED_OFFSETS = offsets('A');
    static final BlockPos INPUT_TANK = offsets('T').get(0);
    static final BlockPos OUTPUT_TANK = offsets('O').get(0);
    private static final List<BlockPos> TANK_OFFSETS = List.of(INPUT_TANK, OUTPUT_TANK);
    private static MultiblockPattern pattern;

    private RefineryStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.refineryController.blockID).described("controller"))
                .where('F', BlockMatcher.blockId(MATEBlocks.basicMachineStructure.blockID)
                        .described("basic_machine_structure"))
                .where('A', BlockMatcher.blockId(MATEBlocks.advancedMachineFrame.blockID)
                        .described("advanced_machine_frame"))
                .where('T', BlockMatcher.blockId(MATEBlocks.kineticMithrilFluidTank.blockID)
                        .and(BlockMatcher.tileEntity(FluidTankTile.class)).described("input_tank"))
                .where('O', BlockMatcher.blockId(MATEBlocks.kineticMithrilFluidTank.blockID)
                        .and(BlockMatcher.tileEntity(FluidTankTile.class)).described("output_tank"))
                .build());
    }

    static Block expectedBlock(BlockPos localPos) {
        char symbol = LAYERS.get(localPos.y()).get(localPos.z()).charAt(localPos.x() + ANCHOR_X);
        return switch (symbol) {
            case 'C' -> MATEBlocks.refineryController;
            case 'F' -> MATEBlocks.basicMachineStructure;
            case 'A' -> MATEBlocks.advancedMachineFrame;
            case 'T', 'O' -> MATEBlocks.kineticMithrilFluidTank;
            default -> throw new IllegalArgumentException("Unknown refinery part: " + symbol);
        };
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
            offsets = BASIC_OFFSETS;
        } else if (part == MATEBlocks.advancedMachineFrame) {
            offsets = ADVANCED_OFFSETS;
        } else if (part == MATEBlocks.kineticMithrilFluidTank) {
            offsets = TANK_OFFSETS;
        } else {
            return false;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
                BlockPos delta = rotation.rotate(offset);
                int cx = x - delta.x(), cy = y - delta.y(), cz = z - delta.z();
                if (cy >= 0 && cy < 256
                        && (!(access instanceof World world) || world.blockExists(cx, cy, cz))
                        && access.getBlockId(cx, cy, cz) == MATEBlocks.refineryController.blockID
                        && (access.getBlockMetadata(cx, cy, cz) & (FORMED | FACING_MASK))
                        == (FORMED | rotation.ordinal())) {
                    return true;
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
