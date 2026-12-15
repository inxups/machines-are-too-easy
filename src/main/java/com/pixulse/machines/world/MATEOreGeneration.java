package com.pixulse.machines.world;

import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.world.Dimension;
import moddedmite.rustedironcore.api.world.MinableWorldGen;
import net.minecraft.Block;

import static com.pixulse.machines.register.IndustrialPart.*;

public final class MATEOreGeneration {
    private static final int TIN_VEIN_SIZE = 6;
    private static final int TIN_OVERWORLD_FREQUENCY = 25;
    private static final int TIN_UNDERWORLD_FREQUENCY = 25;
    private static final int TIN_OVERWORLD_MAX_Y = 96;

    private MATEOreGeneration() {
    }

    public static void register(Block tinOre) {
        int blockId = tinOre.blockID;
        Handlers.OreGeneration.register(event -> {
            for (var rock : java.util.List.of(LIMESTONE, ROCK_SALT, KAOLIN, SULFUR_ORE, LATERITE, BAUXITE, CHROMITE, LEAD_ORE)) {
                boolean common = rock == LIMESTONE || rock == ROCK_SALT || rock == KAOLIN;
                var vein = new MinableWorldGen(rock.block.blockID, common ? 9 : 5)
                        .setMinVeinHeight(MinableWorldGen.BOTTOM_HEIGHT)
                        .setMaxVeinHeight(common ? 96 : 48)
                        .setRandomVeinHeight(MinableWorldGen.STANDARD_RANDOM_HEIGHT);
                event.register(Dimension.OVERWORLD, vein, common ? 8 : 3, true);
            }
            MinableWorldGen overworldTin = new MinableWorldGen(blockId, TIN_VEIN_SIZE)
                    .setMinVeinHeight(MinableWorldGen.BOTTOM_HEIGHT)
                    .setMaxVeinHeight(TIN_OVERWORLD_MAX_Y)
                    .setRandomVeinHeight(MinableWorldGen.STANDARD_RANDOM_HEIGHT);
            event.register(Dimension.OVERWORLD, overworldTin, TIN_OVERWORLD_FREQUENCY, true);

            MinableWorldGen underworldTin = new MinableWorldGen(blockId, TIN_VEIN_SIZE)
                    .setMinVeinHeight(MinableWorldGen.BOTTOM_HEIGHT)
                    .setMaxVeinHeight(MinableWorldGen.ROOF_HEIGHT)
                    .setRandomVeinHeight(MinableWorldGen.STANDARD_RANDOM_HEIGHT);
            event.register(Dimension.UNDERWORLD, underworldTin, TIN_UNDERWORLD_FREQUENCY, true);
        });
    }
}
