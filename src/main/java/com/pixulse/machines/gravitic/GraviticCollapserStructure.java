package com.pixulse.machines.gravitic;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.Block;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.List;

public final class GraviticCollapserStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_collapser");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    public static final int FACING_MASK = 3;

    public static final String KEY_ENERGY_HATCHES = "energy_hatches";
    public static final String KEY_ITEM_HATCHES = "item_hatches";
    public static final String KEY_FLUID_HATCHES = "fluid_hatches";

    public static final int MIN_HATCHES_PER_TYPE = 1;
    public static final int MAX_HATCHES_PER_TYPE = 4;

    public static final List<List<String>> LAYERS = List.of(
            List.of("RRCRR", "RMMMR", "RMPMR", "RMMMR", "RRRRR"),
            List.of("H...H", ".....", ".....", ".....", "H...H"),
            List.of("M...M", ".....", ".....", ".....", "M...M"),
            List.of("M...M", ".....", ".....", ".....", "M...M"),
            List.of("H...H", ".....", ".....", ".....", "H...H"),
            List.of("HHHHH", "HMMMH", "HMPMH", "HMMMH", "HHHHH")
    );

    public static final List<List<String>> EMI_LAYERS = List.of(
            List.of("EHCIL", "HMMMH", "HMPMH", "HMMMH", "HHHHH"),
            List.of("H...H", ".....", ".....", ".....", "H...H"),
            List.of("M...M", ".....", ".....", ".....", "M...M"),
            List.of("M...M", ".....", ".....", ".....", "M...M"),
            List.of("H...H", ".....", ".....", ".....", "H...H"),
            List.of("HHHHH", "HMMMH", "HMPMH", "HMMMH", "HHHHH")
    );

    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final int ANCHOR_X = LAYERS.get(0).get(0).indexOf('C');
    private static final List<BlockPos> CASING_OFFSETS = offsets('H');
    private static final List<BlockPos> RING_OFFSETS = offsets('R');
    private static final List<BlockPos> COIL_OFFSETS = offsets('M');
    private static final List<BlockPos> POLE_OFFSETS = offsets('P');
    private static MultiblockPattern pattern;

    private GraviticCollapserStructure() {
    }

    public static void register() {
        var builder = MultiblockPattern.builder();
        for (List<String> layer : LAYERS) {
            builder.layer(layer.toArray(String[]::new));
        }
        BlockMatcher ringMatcher = BlockMatcher.blocks(
                        MATEBlocks.graviticCasing,
                        MATEBlocks.graviticEnergyHatch,
                        MATEBlocks.graviticItemHatch,
                        MATEBlocks.graviticFluidHatch)
                .onMatch((view, x, y, z, blockId, meta, tile, context) -> {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (blockId == MATEBlocks.graviticEnergyHatch.blockID) {
                        context.addPosition(KEY_ENERGY_HATCHES, pos);
                    } else if (blockId == MATEBlocks.graviticItemHatch.blockID) {
                        context.addPosition(KEY_ITEM_HATCHES, pos);
                    } else if (blockId == MATEBlocks.graviticFluidHatch.blockID) {
                        context.addPosition(KEY_FLUID_HATCHES, pos);
                    }
                })
                .described("ring_port");

        pattern = Multiblocks.registerPattern(ID, builder.anchor('C')
                .where('C', BlockMatcher.blockId(MATEBlocks.graviticCollapserController.blockID).described("controller"))
                .where('R', ringMatcher)
                .where('H', BlockMatcher.blockId(MATEBlocks.graviticCasing.blockID).described("casing"))
                .where('M', BlockMatcher.blockId(MATEBlocks.graviticCoil.blockID).described("coil"))
                .where('P', BlockMatcher.blockId(MATEBlocks.graviticFocalPole.blockID).described("focal_pole"))
                .where('.', BlockMatcher.air().described("air"))
                .whereContext(ctx -> validCount(ctx.getPositions(KEY_ENERGY_HATCHES).size()), "energy_hatch_count")
                .whereContext(ctx -> validCount(ctx.getPositions(KEY_ITEM_HATCHES).size()), "item_hatch_count")
                .whereContext(ctx -> validCount(ctx.getPositions(KEY_FLUID_HATCHES).size()), "fluid_hatch_count")
                .build());
    }

    private static boolean validCount(int count) {
        return count >= MIN_HATCHES_PER_TYPE && count <= MAX_HATCHES_PER_TYPE;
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

    public static BlockPos singularityBlock(int cx, int cy, int cz, StructureRotation rotation) {
        BlockPos delta = rotation.rotate(0, 2, 2);
        return new BlockPos(cx + delta.x(), cy + delta.y(), cz + delta.z());
    }

    public static double[] singularityCenter(int cx, int cy, int cz, StructureRotation rotation) {
        BlockPos delta = rotation.rotate(0, 0, 2);
        return new double[]{cx + delta.x() + 0.5D, cy + 3.0D, cz + delta.z() + 0.5D};
    }

    /**
     * Returns true if this block should hide its own JSON block mesh when the main well is formed.
     * Y=0 outer ring ('R') blocks keep their block mesh so variable hatch placements never z-fight.
     */
    public static boolean shouldHideWhenFormed(IBlockAccess access, int x, int y, int z, Block part) {
        if (part == MATEBlocks.graviticCasing) {
            return matchesController(access, x, y, z, CASING_OFFSETS);
        }
        if (part == MATEBlocks.graviticCoil) {
            return matchesController(access, x, y, z, COIL_OFFSETS);
        }
        if (part == MATEBlocks.graviticFocalPole) {
            return matchesController(access, x, y, z, POLE_OFFSETS);
        }
        return false;
    }

    public static boolean isFormedPart(IBlockAccess access, int x, int y, int z, Block part) {
        return findFormedController(access, x, y, z, part) != null;
    }

    public static BlockPos findFormedController(IBlockAccess access, int x, int y, int z, Block part) {
        if (part == null) {
            return null;
        }
        if (part == MATEBlocks.graviticCasing) {
            BlockPos found = findController(access, x, y, z, CASING_OFFSETS);
            return found != null ? found : findController(access, x, y, z, RING_OFFSETS);
        }
        if (part == MATEBlocks.graviticCoil) {
            return findController(access, x, y, z, COIL_OFFSETS);
        }
        if (part == MATEBlocks.graviticFocalPole) {
            return findController(access, x, y, z, POLE_OFFSETS);
        }
        if (part == MATEBlocks.graviticEnergyHatch
                || part == MATEBlocks.graviticItemHatch
                || part == MATEBlocks.graviticFluidHatch) {
            return findController(access, x, y, z, RING_OFFSETS);
        }
        return null;
    }

    public static boolean activateFormedPart(World world, int x, int y, int z, Block part, EntityPlayer player) {
        for (var structure : MultiblockTracker.findAt(world, x, y, z)) {
            if (structure.owner() instanceof GraviticCollapserTile collapser && collapser.openGui(player)) {
                return true;
            }
        }
        BlockPos controllerPos = findFormedController(world, x, y, z, part);
        if (controllerPos != null
                && world.getBlockTileEntity(controllerPos.x(), controllerPos.y(), controllerPos.z())
                instanceof GraviticCollapserTile collapser) {
            return collapser.interactAndOpen(player);
        }
        return false;
    }

    private static boolean matchesController(IBlockAccess access, int x, int y, int z, List<BlockPos> offsets) {
        return findController(access, x, y, z, offsets) != null;
    }

    private static BlockPos findController(IBlockAccess access, int x, int y, int z, List<BlockPos> offsets) {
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
                if (access.getBlockId(cx, cy, cz) == MATEBlocks.graviticCollapserController.blockID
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
