package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.IndustrialMachine;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.List;
import com.pixulse.machines.machine.MachinePattern;

public final class AssemblerStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "assembler");
    public static final int FORMED = 4;
    public static final int RUNNING = 8;
    // Vertical 2x2: bottom row CF, top row FF.
    public static final List<List<String>> LAYERS = List.of(List.of("CF"), List.of("FF"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final List<BlockPos> FRAME_OFFSETS = offsets('F');
    private static MultiblockPattern pattern;

    private AssemblerStructure() {
    }

    public static void register() {
        pattern = MachinePattern.of(ID, LAYERS, 'C')
                .block('C', MATEBlocks.assemblerController, "controller")
                .frames()
                .register();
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

    // Build the rotated lookup once per material, outside the per-frame meshing loop.
    private record Probe(int x,int y,int z,int facing,int[] controllers) {}
    private static final java.util.concurrent.ConcurrentMap<Block,Probe[]> PROBES =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static Probe[] probes(Block part) {
        var probes = new ArrayList<Probe>();
        for (var entry : IndustrialMachine.candidates(part).entrySet()) {
            int[] ids = entry.getValue().stream().mapToInt(m -> m.controller.blockID).toArray();
            for (var rotation : ROTATIONS) {
                var off = rotation.rotate(entry.getKey());
                probes.add(new Probe(off.x(),off.y(),off.z(),rotation.ordinal(),ids));
            }
        }
        probes.sort(java.util.Comparator.comparingInt(p -> Math.abs(p.x)+p.y+Math.abs(p.z)));
        return probes.toArray(Probe[]::new);
    }

    /** Check the controller metadata without loading neighbouring chunks. */
    public static boolean industrialPart(IBlockAccess world, int x, int y, int z, Block block) {
        if (world == null || block == null) return false;
        for (Probe probe : PROBES.computeIfAbsent(block,AssemblerStructure::probes)) {
            int cx=x-probe.x, cy=y-probe.y, cz=z-probe.z;
            if (cy < 0 || cy >= 256 || (world instanceof World level && !level.blockExists(cx, cy, cz))) continue;
            int id = world.getBlockId(cx, cy, cz);
            if (id == 0) continue;
            for (int controller : probe.controllers) {
                if (id == controller && (world.getBlockMetadata(cx,cy,cz) & (FORMED|3)) == (FORMED|probe.facing))
                    return true;
            }
        }
        return false;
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
