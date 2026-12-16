package com.pixulse.machines.register;

import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import net.minecraft.Item;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialAlloy.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;
import static com.pixulse.machines.register.IndustrialRecipes.*;
import static com.pixulse.machines.register.MATEBlocks.*;
import static com.pixulse.machines.register.MATEItems.*;

/** The five upstream processes meet in the housing, including for previously built assemblers. */
final class HeavyIndustryRecipes {
    private HeavyIndustryRecipes() {}

    static void register() {
        // Bootstrap with ordinary pumps, valves and motors. No precision parts or oil derivatives.
        assemble("oil_probe", s(OIL_PROBE, 1), s(copperCoil, 2), s(brassPlate, 2),
                s(Item.redstone, 2), s(steelRod, 1));
        assemble(PRECISION_WASHER.key, s(PRECISION_WASHER.controller, 1), s(PRESSURE_FRAME, 1),
                s(ELECTRIC_PUMP, 1), s(VALVE, 2), s(steelPlate, 2), s(brassEnergyPipe, 1));
        assemble(HEAT_TREATMENT_FURNACE.key, s(HEAT_TREATMENT_FURNACE.controller, 1), s(THERMAL_FRAME, 1),
                s(HEATING_ELEMENT, 2), s(HEAT_RESISTANT_STEEL.plate, 2), s(VALVE, 1), s(brassEnergyPipe, 1));

        chemistry();
        machining();
        precision();
    }

    private static void chemistry() {
        process(REACTOR, "phenolic", s(CAUSTIC_SODA, 1)).feed(PHENOL_FRACTION, 250).out(s(PHENOLIC_RESIN, 4));
        process(STAMPING_PRESS, "engineering_plastic", s(PHENOLIC_RESIN, 1), s(rawPlastic, 1))
                .out(s(ENGINEERING_PLASTIC, 2));
        process(STAMPING_PRESS, "insulators", s(ENGINEERING_PLASTIC, 1), s(CERAMIC, 1))
                .out(s(PHENOLIC_INSULATOR, 4));
        process(SINTERING_FURNACE, "pitch_electrode", s(PITCH, 1), s(CARBON_ROD, 2))
                .out(s(PITCH_ELECTRODE, 2));
        process(CENTRIFUGE, "carbon_black").feed(HEAVY_OIL, 250).out(s(CARBON_BLACK, 4));
        process(REACTOR, "additive", s(QUICKLIME, 1)).feed(NAPHTHA, 200).liquid(OIL_ADDITIVE, 400).out();
        process(REACTOR, "industrial_oil").feed(HEAVY_OIL, 250).second(OIL_ADDITIVE, 50)
                .liquid(INDUSTRIAL_LUBRICANT, 300).out();
        process(REACTOR, "cleaner", s(CAUSTIC_SODA, 1)).feed(KEROSENE, 150)
                .liquid(PRECISION_CLEANER, 300).out();
        process(REACTOR, "insulating_oil", s(CARBON_DUST, 1)).feed(KEROSENE, 150)
                .liquid(INSULATING_OIL, 125).out();
        process(REACTOR, "quench_oil").feed(INDUSTRIAL_LUBRICANT, 100).second(OIL_ADDITIVE, 100)
                .liquid(QUENCH_OIL, 200).out();
        process(REACTOR, "cutting_fluid").feed(DISTILLED_WATER, 250).second(INDUSTRIAL_LUBRICANT, 50)
                .liquid(CUTTING_FLUID, 300).out();
        process(REACTOR, "coolant", s(CAUSTIC_SODA, 1)).feed(DISTILLED_WATER, 1000)
                .liquid(COOLANT, 1000).out();
        process(REACTOR, "electrolyte", s(ROCK_SALT, 1)).feed(DISTILLED_WATER, 500)
                .liquid(ELECTROLYTE, 500).out();
        process(HV_ELECTROLYZER, "electrolyte").feed(ELECTROLYTE, 500).at(0, 0, 512)
                .power(160, 256).liquid(HYDROGEN, 750).liquid(CHLORINE, 750).out(s(CAUSTIC_SODA, 3));
        process(REACTOR, "industrial_rubber", s(RUBBER_SHEET, 2), s(CARBON_BLACK, 1))
                .feed(OIL_ADDITIVE, 50).out(s(INDUSTRIAL_RUBBER, 2));
        process(STAMPING_PRESS, "industrial_seal", s(INDUSTRIAL_RUBBER, 1)).out(s(INDUSTRIAL_SEAL, 4));
    }

    private static void machining() {
        process(ROLLING_MILL, "refined_plate", s(REFINED_STEEL_INGOT, 1)).out(s(REFINED_STEEL_PLATE, 1));
        process(LATHE, "refined_rod", s(REFINED_STEEL_INGOT, 1)).out(s(REFINED_STEEL_ROD, 2));
        process(PICKLING_VAT, "steel", s(REFINED_STEEL_PLATE, 4)).feed(ACID, 250).out(s(PICKLED_STEEL, 4));
        process(PICKLING_VAT, "copper", s(copperPlate, 4)).feed(ACID, 250).out(s(PICKLED_COPPER, 4));
        process(PICKLING_VAT, "chrome", s(CHROMIUM_STEEL.plate, 4)).feed(ACID, 250).out(s(PICKLED_CHROME, 4));
        process(PRECISION_WASHER, "steel", s(PICKLED_STEEL, 4)).feed(DISTILLED_WATER, 100)
                .second(PRECISION_CLEANER, 50).out(s(CLEAN_STEEL, 4));
        process(PRECISION_WASHER, "copper", s(PICKLED_COPPER, 4)).feed(DISTILLED_WATER, 100)
                .second(PRECISION_CLEANER, 50).out(s(CLEAN_COPPER, 4));
        process(PRECISION_WASHER, "bearing", s(BEARING, 2)).feed(DISTILLED_WATER, 100)
                .second(PRECISION_CLEANER, 50).out(s(CLEAN_BEARING, 2));
        process(WIRE_MILL, "precision", s(CLEAN_COPPER, 1)).out(s(PRECISION_WIRE, 4));

        process(HEAT_TREATMENT_FURNACE, "quench", s(REFINED_STEEL_ROD, 4)).feed(QUENCH_OIL, 100)
                .at(1100, 0, 0).power(240, 96).out(s(QUENCHED_ROD, 4));
        process(HEAT_TREATMENT_FURNACE, "temper", s(HIGH_SPEED_STEEL.ingot, 2)).feed(QUENCH_OIL, 100)
                .at(1450, 0, 0).power(320, 128).out(s(HARDENED_TOOL_STEEL, 2));
        process(HEAT_TREATMENT_FURNACE, "anneal", s(SPRING_STEEL.wire, 4))
                .at(800, 0, 0).power(160, 64).out(s(TEMPERED_WIRE, 4));
        process(STAMPING_PRESS, "steel_blank", s(REFINED_STEEL_PLATE, 1)).out(s(STEEL_GEAR_BLANK, 2));
        process(HEAT_TREATMENT_FURNACE, "carburize", s(STEEL_GEAR_BLANK, 4), s(CARBON_BLACK, 1))
                .at(1200, 0, 0).power(280, 96).out(s(HARDENED_BLANK, 4));
        process(MILLING_MACHINE, "hardened", s(HARDENED_BLANK, 1)).out(s(HARDENED_GEAR, 1));
        process(PRECISION_LATHE, "bearing", s(CLEAN_BEARING, 2), s(PICKLED_CHROME, 1))
                .feed(CUTTING_FLUID, 100).power(200, 64).out(s(PRECISION_BEARING, 2));

        // Phase II purification still requires converter steel.
        process(ARC_FURNACE, "purify", s(REFINED_STEEL_INGOT, 4), s(PITCH_ELECTRODE, 1))
                .at(1950, 0, 512).power(240, 384).out(s(STEEL_BILLET, 4));
        process(VACUUM_FURNACE, "degassing", s(STEEL_BILLET, 4)).feed(COOLANT, 250)
                .at(1500, 100, 0).power(320, 384).out(s(PURE_STEEL_INGOT, 4));
    }

    private static void precision() {
        assemble("precision_motor", s(PRECISION_MOTOR, 1), s(electricMotor, 1), s(PRECISION_WIRE, 4),
                s(PRECISION_BEARING, 1), s(PHENOLIC_INSULATOR, 1), s(PRECISION_SHAFT, 1));
        // A pressure test is part of each housing batch, even when reusing an existing assembler.
        AssemblerRecipeRegistry.register(new AssemblerRecipe("precision_housing",
                ingredients(s(CLEAN_STEEL, 4), s(PHENOLIC_INSULATOR, 2), s(INDUSTRIAL_SEAL, 2),
                        s(HARDENED_GEAR, 2), s(PRECISION_BEARING, 2), s(TEMPERED_WIRE, 2), s(SENSOR, 1)),
                COMPRESSED_AIR, 500, s(PRECISION_HOUSING, 2), 240, 48));

        AssemblerRecipeRegistry.register(new AssemblerRecipe(PRECISION_ASSEMBLER.key,
                ingredients(s(PRECISION_FRAME, 2), s(PRECISION_HOUSING, 2), s(PRECISION_SHAFT, 4),
                        s(PRECISION_BEARING, 4), s(SENSOR, 2), s(PRECISION_MOTOR, 2),
                        s(INDUSTRIAL_SEAL, 4), s(PHENOLIC_INSULATOR, 4), s(HARDENED_GEAR, 4)),
                null, 0, s(PRECISION_ASSEMBLER.controller, 1), 2400, 128));

        process(PRECISION_ASSEMBLER, "transformer", s(IRON_CORE, 4), s(MITHRIL_COPPER.wire, 8),
                s(MITHRIL_STEEL.plate, 2), s(CERAMIC, 4), s(INSULATION, 4), s(SOLDER, 2),
                s(PRECISION_HOUSING, 1), s(CLEAN_COPPER, 2), s(BREAKER, 2))
                .feed(INSULATING_OIL, 125).power(800, 128).out(s(TRANSFORMER, 1));
        process(PRECISION_ASSEMBLER, "heating_core", s(HEATING_ELEMENT, 4), s(HEAT_RESISTANT_STEEL.plate, 2),
                s(ADAMANTIUM_TUNGSTEN.rod, 2), s(SENSOR, 2), s(CERAMIC, 2), s(PRECISION_HOUSING, 1),
                s(HARDENED_TOOL_STEEL, 1), s(PHENOLIC_INSULATOR, 2)).power(800, 128).out(s(HEATING_CORE, 1));
        process(PRECISION_ASSEMBLER, "pressure_unit", s(CHROMOLY_STEEL.plate, 2), s(ADAMANTIUM_STEEL.plate, 2),
                s(PRECISION_SHAFT, 2), s(PRECISION_BEARING, 2), s(INDUSTRIAL_SEAL, 4), s(VALVE, 1),
                s(COMPRESSED_CELL, 1), s(PRECISION_HOUSING, 1), s(QUENCHED_ROD, 2))
                .power(800, 128).out(s(PRESSURE_UNIT, 1));
    }
}
