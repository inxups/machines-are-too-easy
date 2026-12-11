package com.pixulse.machines.world;

import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.world.Dimension;
import net.minecraft.Block;
import net.minecraft.World;
import net.minecraft.WorldGenerator;

import java.util.Random;

public final class OilDepositGenerator extends WorldGenerator {
    private static final int MIN_Y = 10;
    private static final int MAX_Y = 24;
    private static final int LONG_RADIUS = 2;
    private static final int SHORT_RADIUS = 1;

    private final int sourceBlockId;

    private OilDepositGenerator(Block source) {
        this.sourceBlockId = source.blockID;
    }

    public static void register(Block source) {
        Handlers.BiomeDecoration.register(event -> event
                .register(Dimension.OVERWORLD, new OilDepositGenerator(source))
                .setChance(32)
                .setHeightSupplier((context, x, z) -> MIN_Y + context.rand().nextInt(MAX_Y - MIN_Y)));
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        boolean alongX = random.nextBoolean();
        int xRadius = alongX ? LONG_RADIUS : SHORT_RADIUS;
        int zRadius = alongX ? SHORT_RADIUS : LONG_RADIUS;

        // Check the entire footprint and a one-block shell before altering the terrain.
        for (int dx = -xRadius - 1; dx <= xRadius + 1; dx++) {
            for (int dz = -zRadius - 1; dz <= zRadius + 1; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    if (world.getBlock(x + dx, y + dy, z + dz) != Block.stone) {
                        return false;
                    }
                }
            }
        }

        int shortAxisWeight = 1 + random.nextInt(2);
        for (int dx = -xRadius; dx <= xRadius; dx++) {
            for (int dz = -zRadius; dz <= zRadius; dz++) {
                int along = Math.abs(alongX ? dx : dz);
                int across = Math.abs(alongX ? dz : dx);
                int distance = along + across * shortAxisWeight;
                for (int layer = 0; layer <= 1 && distance + layer <= LONG_RADIUS; layer++) {
                    // The default WorldGenerator placement sends block updates without notifying neighbors.
                    setBlock(world, x + dx, y + layer, z + dz, sourceBlockId);
                }
            }
        }
        return true;
    }
}
