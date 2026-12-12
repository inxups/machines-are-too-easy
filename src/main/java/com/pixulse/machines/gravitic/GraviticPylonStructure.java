package com.pixulse.machines.gravitic;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import net.minecraft.Block;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.List;

public final class GraviticPylonStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_pylon");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;

    public static final List<List<String>> LAYERS = List.of(
            List.of("S"),
            List.of("H"),
            List.of("M"),
            List.of("M"),
            List.of("P")
    );

    private static MultiblockPattern pattern;

    private GraviticPylonStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        pattern = Multiblocks.registerPattern(ID, builder.anchor('S')
                .where('S', BlockMatcher.blockId(MATEBlocks.graviticPylonController.blockID).described("pylon_controller"))
                .where('H', BlockMatcher.blockId(MATEBlocks.graviticCasing.blockID).described("casing"))
                .where('M', BlockMatcher.blockId(MATEBlocks.graviticCoil.blockID).described("coil"))
                .where('P', BlockMatcher.blockId(MATEBlocks.graviticFocalPole.blockID).described("focal_pole"))
                .build());
    }

    public static MultiblockPattern pattern() {
        return pattern;
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        return findFormedController(access, x, y, z, part) != null;
    }

    public static BlockPos findFormedController(IBlockAccess access, int x, int y, int z, Block part) {
        if (part == MATEBlocks.graviticCasing && isFormedControllerAt(access, x, y - 1, z)) {
            return new BlockPos(x, y - 1, z);
        }
        if (part == MATEBlocks.graviticCoil) {
            if (isFormedControllerAt(access, x, y - 2, z)) {
                return new BlockPos(x, y - 2, z);
            }
            if (isFormedControllerAt(access, x, y - 3, z)) {
                return new BlockPos(x, y - 3, z);
            }
        }
        if (part == MATEBlocks.graviticFocalPole && isFormedControllerAt(access, x, y - 4, z)) {
            return new BlockPos(x, y - 4, z);
        }
        return null;
    }

    private static boolean isFormedControllerAt(IBlockAccess access, int x, int y, int z) {
        if (y < 0 || y >= 256) {
            return false;
        }
        if (access instanceof World world && !world.blockExists(x, y, z)) {
            return false;
        }
        return access.getBlockId(x, y, z) == MATEBlocks.graviticPylonController.blockID
                && (access.getBlockMetadata(x, y, z) & FORMED) != 0;
    }
}
