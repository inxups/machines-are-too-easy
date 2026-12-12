package com.pixulse.machines.gravitic;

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

public final class GraviticTransmitterStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_transmitter");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    public static final int FACING_MASK = 3;

    public static final List<List<String>> LAYERS = List.of(
            List.of(".T.", "HHH", ".H."),
            List.of("...", ".M.", "..."),
            List.of("...", ".M.", "..."),
            List.of(".H.", "HMH", ".H."),
            List.of("...", ".P.", "...")
    );

    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final int ANCHOR_X = LAYERS.get(0).get(0).indexOf('T');
    private static final List<BlockPos> CASING_OFFSETS = offsets('H');
    private static final List<BlockPos> COIL_OFFSETS = offsets('M');
    private static final List<BlockPos> POLE_OFFSETS = offsets('P');
    private static MultiblockPattern pattern;

    private GraviticTransmitterStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('T')
                .where('T', BlockMatcher.blockId(MATEBlocks.graviticTransmitter.blockID).described("transmitter"))
                .where('H', BlockMatcher.blockId(MATEBlocks.graviticCasing.blockID).described("casing"))
                .where('M', BlockMatcher.blockId(MATEBlocks.graviticCoil.blockID).described("coil"))
                .where('P', BlockMatcher.blockId(MATEBlocks.graviticFocalPole.blockID).described("focal_pole"))
                .where('.', BlockMatcher.air().described("air"))
                .build());
    }

    public static MultiblockPattern pattern() {
        return pattern;
    }

    public static StructureRotation rotation(int metadata) {
        return ROTATIONS.get(metadata & FACING_MASK);
    }

    public static EnumFace front(int metadata) {
        return rotation(metadata).rotate(EnumFace.NORTH);
    }

    public static BlockPos geologyAnchorPos(int tx, int ty, int tz, StructureRotation rotation) {
        BlockPos delta = rotation.rotate(0, -1, 1);
        return new BlockPos(tx + delta.x(), ty + delta.y(), tz + delta.z());
    }

    public static BlockPos centerPos(int tx, int ty, int tz, StructureRotation rotation) {
        BlockPos delta = rotation.rotate(0, 0, 1);
        return new BlockPos(tx + delta.x(), ty + delta.y(), tz + delta.z());
    }

    public static boolean checkRiftHeadroom(World world, int tx, int ty, int tz, StructureRotation rotation) {
        if (world == null) {
            return false;
        }
        BlockPos center = centerPos(tx, ty, tz, rotation);
        return isAir(world, center.x(), ty + 5, center.z()) && isAir(world, center.x(), ty + 6, center.z());
    }

    private static boolean isAir(World world, int x, int y, int z) {
        return y >= 0 && y < 256 && world.blockExists(x, y, z) && world.getBlockId(x, y, z) == 0;
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        return findFormedController(access, x, y, z, part) != null;
    }

    public static BlockPos findFormedController(IBlockAccess access, int x, int y, int z, Block part) {
        List<BlockPos> offsets;
        if (part == MATEBlocks.graviticCasing) {
            offsets = CASING_OFFSETS;
        } else if (part == MATEBlocks.graviticCoil) {
            offsets = COIL_OFFSETS;
        } else if (part == MATEBlocks.graviticFocalPole) {
            offsets = POLE_OFFSETS;
        } else {
            return null;
        }
        for (StructureRotation rotation : ROTATIONS) {
            for (BlockPos offset : offsets) {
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
                if (access.getBlockId(cx, cy, cz) == MATEBlocks.graviticTransmitter.blockID
                        && (access.getBlockMetadata(cx, cy, cz) & (FORMED | FACING_MASK))
                        == (FORMED | rotation.ordinal())) {
                    return new BlockPos(cx, cy, cz);
                }
            }
        }
        return null;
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
