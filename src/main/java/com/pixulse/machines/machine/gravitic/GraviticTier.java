package com.pixulse.machines.machine.gravitic;

import net.minecraft.Block;
import net.minecraft.BlockMantleOrCore;
import net.minecraft.World;

public final class GraviticTier {
    public static final int NONE = 0;
    public static final int TIER_1 = 1;
    public static final int TIER_2 = 2;
    public static final int TIER_3 = 3;

    public static final int IGNITION_TIER_2 = 80_000;
    public static final int IGNITION_TIER_3 = 200_000;

    public static final int UPKEEP_TIER_1 = 0;
    public static final int UPKEEP_TIER_2 = 128;
    public static final int UPKEEP_TIER_3 = 256;

    private GraviticTier() {
    }

    public static int clamp(int tier) {
        return Math.max(TIER_1, Math.min(TIER_3, tier));
    }

    public static int upkeepPerPylon(int tier) {
        return switch (tier) {
            case TIER_2 -> UPKEEP_TIER_2;
            case TIER_3 -> UPKEEP_TIER_3;
            default -> UPKEEP_TIER_1;
        };
    }

    public static int ignitionCost(int tier) {
        return switch (tier) {
            case TIER_2 -> IGNITION_TIER_2;
            case TIER_3 -> IGNITION_TIER_3;
            default -> 0;
        };
    }

    public static int detectGeologicalTier(World world, int x, int y, int z) {
        if (world == null || y < 0 || y >= 256 || !world.blockExists(x, y, z)) {
            return NONE;
        }
        int blockId = world.getBlockId(x, y, z);
        if (blockId <= 0 || blockId >= Block.blocksList.length) {
            return NONE;
        }
        Block block = Block.blocksList[blockId];
        if (block == null) {
            return NONE;
        }
        int meta = world.getBlockMetadata(x, y, z);
        if (world.isUnderworld() && BlockMantleOrCore.isMantle(block, meta)) {
            return TIER_2;
        }
        if (world.isTheNether() && BlockMantleOrCore.isCore(block, meta)) {
            return TIER_3;
        }
        return NONE;
    }

    public static int primaryColorArgb(int tier) {
        return switch (tier) {
            case TIER_2 -> 0xFF8B5CF6;
            case TIER_3 -> 0xFFF97316;
            default -> 0xFF4CA89A;
        };
    }

    public static int glowColorArgb(int tier) {
        return switch (tier) {
            case TIER_2 -> 0xFFD8B4FE;
            case TIER_3 -> 0xFFFEF08A;
            default -> 0xFF8ED6C8;
        };
    }

    public static String translationKey(int tier) {
        return switch (tier) {
            case TIER_1 -> "mate.gravitic.tier.1";
            case TIER_2 -> "mate.gravitic.tier.2";
            case TIER_3 -> "mate.gravitic.tier.3";
            default -> "mate.gravitic.tier.0";
        };
    }

    public static String roman(int tier) {
        return switch (tier) {
            case TIER_1 -> "I";
            case TIER_2 -> "II";
            case TIER_3 -> "III";
            default -> "-";
        };
    }

    public static String dimensionKey(int dimensionId) {
        return switch (dimensionId) {
            case 0 -> "mate.dim.overworld";
            case -1 -> "mate.dim.nether";
            case -2 -> "mate.dim.underworld";
            case 1 -> "mate.dim.end";
            default -> "mate.dim.unknown";
        };
    }
}
