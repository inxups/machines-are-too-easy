package com.pixulse.machines.world;

import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.events.BiomeDecorationRegisterEvent;
import moddedmite.rustedironcore.api.world.Dimension;
import net.minecraft.Block;
import net.minecraft.World;
import net.minecraft.WorldGenerator;

import java.util.Random;

public final class OilDepositGenerator extends WorldGenerator {
    private static final int OVERWORLD_MIN_Y = 10;
    private static final int OVERWORLD_MAX_Y = 24;
    private static final int UNDERWORLD_MIN_Y = 10;
    private static final int UNDERWORLD_MAX_Y = 120;
    private static final int CHUNK_CHANCE = 12;
    private static final int LONG_RADIUS = 2;
    private static final int SHORT_RADIUS = 1;

    private final int sourceBlockId;

    private OilDepositGenerator(Block source) {
        this.sourceBlockId = source.blockID;
    }

    public static void register(Block source) {
        Handlers.BiomeDecoration.register(event -> {
            registerForDimension(event, Dimension.OVERWORLD, source, OVERWORLD_MIN_Y, OVERWORLD_MAX_Y);
            registerForDimension(event, Dimension.UNDERWORLD, source, UNDERWORLD_MIN_Y, UNDERWORLD_MAX_Y);
        });
    }

    private static void registerForDimension(BiomeDecorationRegisterEvent event, Dimension dimension, Block source,
                                             int minY, int maxY) {
        event.register(dimension, new OilDepositGenerator(source))
                .setChance(CHUNK_CHANCE)
                .setHeightSupplier((context, x, z) -> minY + context.rand().nextInt(maxY - minY));
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        // Give fragmented stone layers a few chances, still at most one sealed deposit per attempt.
        int maxY = world.isUnderworld() ? UNDERWORLD_MAX_Y : OVERWORLD_MAX_Y;
        for (int attempt = 0; attempt < 4; attempt++) {
            if (placePocket(world, random, x, y, z)) return true;
            y = 10 + random.nextInt(maxY - 10);
        }
        return false;
    }

    private boolean placePocket(World world, Random random, int x, int y, int z) {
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
