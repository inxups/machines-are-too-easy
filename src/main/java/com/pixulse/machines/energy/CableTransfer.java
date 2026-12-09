package com.pixulse.machines.energy;

import com.pixulse.machines.block.CableBlock;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.EnumFace;
import net.minecraft.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;

public final class CableTransfer {
    private static final int MAX_CABLES = 256;
    private static final EnumFace[] FACES = EnumFace.values();

    private CableTransfer() {
    }

    public static void push(World world, BlockPos origin, EnumFace side, RustedEnergyStorage source, int limit) {
        if (source.isEmpty()) {
            return;
        }
        BlockPos first = neighbor(origin, side);
        if (!loaded(world, first)) {
            return;
        }
        if (!isCable(world, first)) {
            RustedEnergy.pushToSide(world, origin.x(), origin.y(), origin.z(), side, source, limit);
            return;
        }

        var queue = new ArrayDeque<BlockPos>();
        var cables = new HashSet<BlockPos>();
        var endpoints = new LinkedHashSet<Endpoint>();
        queue.add(first);
        cables.add(first);
        while (!queue.isEmpty()) {
            BlockPos cable = queue.remove();
            for (EnumFace face : FACES) {
                BlockPos next = neighbor(cable, face);
                if (next.equals(origin) || !loaded(world, next)) {
                    continue;
                }
                if (isCable(world, next)) {
                    if (cables.size() < MAX_CABLES && cables.add(next)) {
                        queue.add(next);
                    }
                } else if (world.getBlockId(next.x(), next.y(), next.z()) != 0) {
                    endpoints.add(new Endpoint(next, face.getOpposite()));
                }
            }
        }

        // Rotate the starting endpoint each tick so branches can share limited output.
        var targets = new ArrayList<>(endpoints);
        if (targets.isEmpty()) {
            return;
        }
        int start = Math.floorMod(world.getTotalWorldTime(), targets.size());
        int transferred = 0;
        for (int i = 0; i < targets.size() && transferred < limit && !source.isEmpty(); i++) {
            var endpoint = targets.get((start + i) % targets.size());
            var pos = endpoint.pos();
            var storage = RustedEnergy.find(world, pos.x(), pos.y(), pos.z(), endpoint.side());
            transferred += RustedEnergy.move(source, storage, limit - transferred);
        }
    }

    private static boolean loaded(World world, BlockPos pos) {
        return pos.y() >= 0 && pos.y() < 256 && world.blockExists(pos.x(), pos.y(), pos.z());
    }

    private static boolean isCable(World world, BlockPos pos) {
        return world.getBlock(pos.x(), pos.y(), pos.z()) instanceof CableBlock;
    }

    private static BlockPos neighbor(BlockPos pos, EnumFace face) {
        return new BlockPos(face.getNeighborX(pos.x()), face.getNeighborY(pos.y()), face.getNeighborZ(pos.z()));
    }

    private record Endpoint(BlockPos pos, EnumFace side) {
    }
}
