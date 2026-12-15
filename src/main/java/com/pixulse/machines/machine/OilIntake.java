package com.pixulse.machines.machine;

import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.BlockView;
import net.minecraft.EnumFace;

import java.util.ArrayDeque;
import java.util.HashSet;

/** Match the two-layer, radius-two deposits created by OilDepositGenerator.
 * Drain the farthest connected source first so the inlet stays submerged. */
public final class OilIntake {
    private OilIntake() {}

    public static BlockPos find(BlockView view, BlockPos inlet, int sourceId) {
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        queue.add(inlet);
        BlockPos last = null;
        while (!queue.isEmpty()) {
            var p = queue.removeFirst();
            if (!visited.add(p) || p.y() < 0 || p.y() > inlet.y() || p.y() < inlet.y() - 1
                    || Math.abs(p.x() - inlet.x()) > 2 || Math.abs(p.z() - inlet.z()) > 2
                    || !view.isLoaded(p) || view.getBlockId(p) != sourceId || view.getBlockMetadata(p) != 0) {
                continue;
            }
            last = p;
            for (var face : EnumFace.values()) queue.add(p.offset(face));
        }
        return last;
    }
}
