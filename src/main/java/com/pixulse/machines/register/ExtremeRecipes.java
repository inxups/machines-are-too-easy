package com.pixulse.machines.register;

import net.minecraft.Block;
import net.minecraft.Item;
import net.minecraft.ItemStack;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialAlloy.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;
import static com.pixulse.machines.register.IndustrialRecipes.*;
import static com.pixulse.machines.register.MATEBlocks.*;
import static com.pixulse.machines.register.MATEItems.*;

/** Phase II. Input order is controller, secondary tank. Output tanks follow liquid() order. */
final class ExtremeRecipes {
    private ExtremeRecipes() {}

    static void register() {
        controllers();
        utilities();
        metallurgy();
        cryogenics();
        hydrocarbons();
        precision();
        gravity();
    }

    private static void controller(IndustrialMachine machine, ItemStack... parts) {
        process(PRECISION_ASSEMBLER, machine.key, parts).power(800, 128).out(s(machine.controller, 1));
    }

    private static void controllers() {
        controller(HV_ELECTROLYZER, s(TRANSFORMER, 1), s(MECHANICAL_FRAME, 1), s(PRESSURE_FRAME, 1), s(ELECTRODE, 2));
        controller(TUBE_FURNACE, s(HEATING_CORE, 1), s(THERMAL_FRAME, 1), s(HEAT_RESISTANT_STEEL.plate, 2), s(SENSOR, 1));
        controller(ADSORBER, s(PRESSURE_UNIT, 1), s(PRESSURE_FRAME, 1), s(VALVE, 2), s(SEAL, 4));
        controller(SALT_CELL, s(TRANSFORMER, 1), s(HEATING_CORE, 1), s(THERMAL_FRAME, 1), s(CERAMIC, 4), s(PITCH_ELECTRODE, 2));
        controller(ARC_FURNACE, s(TRANSFORMER, 1), s(HEATING_CORE, 1), s(PITCH_ELECTRODE, 3));
        controller(SYNTHESIS_TOWER, s(PRESSURE_UNIT, 1), s(HEATING_CORE, 1), s(PRESSURE_FRAME, 2));
        controller(COLD_BOX, s(PRESSURE_UNIT, 1), s(COOLING_UNIT, 1), s(CUPRONICKEL.plate, 4));
        controller(AIR_COLUMN, s(PRESSURE_UNIT, 1), s(SENSOR, 2), s(PRESSURE_FRAME, 2));
        controller(VACUUM_COLUMN, s(PRESSURE_UNIT, 1), s(ELECTRIC_PUMP, 1), s(THERMAL_FRAME, 2));
        controller(OLEFIN_COLUMN, s(PRESSURE_UNIT, 1), s(CUPRONICKEL.plate, 4), s(PRESSURE_FRAME, 2));
        controller(GASIFIER, s(HEATING_CORE, 1), s(VALVE, 2), s(refractoryBricks, 4));
        controller(ZONE_REFINER, s(TRANSFORMER, 1), s(HEATING_CORE, 1), s(PRECISION_SHAFT, 2));
        controller(CIRCUIT_FAB, s(TRANSFORMER, 1), s(PRECISION_COIL, 2), s(SENSOR, 2));
        controller(VACUUM_FURNACE, s(PRESSURE_UNIT, 1), s(HEATING_CORE, 1), s(ELECTRIC_PUMP, 2));
    }

    private static void utilities() {
        process(HV_ELECTROLYZER, "copper", s(Item.ingotCopper, 4)).feed(ACID, 100)
                .at(0, 0, 512).power(300, 192).out(s(PURE_COPPER_INGOT, 4));
        process(HV_ELECTROLYZER, "water").feed(WATER, 3000).at(0, 0, 512).power(240, 512)
                .liquid(HYDROGEN, 2000).liquid(OXYGEN, 1000).out();
        process(ADSORBER, "air").feed(COMPRESSED_AIR, 1000).at(0, 800_000, 0).power(200, 96)
                .liquid(OXYGEN, 250).liquid(NITROGEN, 750).out();
        process(TUBE_FURNACE, "ethanol").feed(ETHANOL, 250).at(650, 0, 0).power(160, 96)
                .liquid(ETHYLENE, 200).liquid(WATER, 50).out();
        process(TUBE_FURNACE, "crack").feed(NAPHTHA, 400).second(STEAM, 250).at(1100, 0, 0)
                .power(200, 128).liquid(ETHYLENE, 400).liquid(PYGAS, 150).out();
        process(REACTOR, "pygas").feed(PYGAS, 150).liquid(SOLVENT, 100).out();
        process(REACTOR, "polymer").feed(ETHYLENE, 200).out(s(POLYETHYLENE, 1));
        process(WIRE_MILL, "pe_insulation", s(POLYETHYLENE, 1)).out(s(INSULATION, 6));
        process(COIL_WINDER, "pure_coil", s(PURE_COPPER_INGOT, 1), s(INSULATION, 1)).out(s(copperCoil, 3));
        process(PRECISION_ASSEMBLER, "industrial_bus", s(PURE_COPPER_INGOT, 4), s(POLYETHYLENE, 2),
                s(ceramicInsulator, 4)).feed(NITROGEN, 750).power(400, 128).out(s(industrialBus, 8));
    }

    private static void metallurgy() {
        process(REACTOR, "leach", s(BAUXITE, 4), s(CAUSTIC_SODA, 2), s(QUICKLIME, 1))
                .feed(WATER, 500).out(s(ALUMINUM_HYDROXIDE, 8), s(SLAG, 1));
        process(REACTOR, "kaolin", s(KAOLIN, 4), s(CAUSTIC_SODA, 2))
                .feed(WATER, 500).out(s(ALUMINUM_HYDROXIDE, 4), s(silicon, 1));
        process(KILN, "calcine", s(ALUMINUM_HYDROXIDE, 4)).liquid(WATER, 250).out(s(ALUMINA, 4));
        process(SINTERING_FURNACE, "alumina", s(ALUMINA, 1)).out(s(CERAMIC, 2));
        process(SALT_CELL, "aluminum", s(ALUMINA, 4), s(ELECTRODE, 1)).at(1230, 0, 512).power(400, 512)
                .liquid(CARBON_DIOXIDE, 500).out(s(ALUMINUM_INGOT, 4));
        process(ROLLING_MILL, "aluminum", s(ALUMINUM_INGOT, 1)).power(60, 32).out(s(ALUMINUM_PLATE, 1));
        crush(s(ALUMINUM_INGOT, 1), s(aluminumDust, 1));
        assemble("aluminum_frame", s(PRECISION_FRAME, 4), s(basicMachineStructure, 1), s(ALUMINUM_PLATE, 4),
                s(BEARING_ALLOY.rod, 1), s(steelRod, 1));
        process(MILLING_MACHINE, "scrap", s(HOUSING, 1)).out(s(SCRAP_STEEL, 1));
        process(ARC_FURNACE, "scrap", s(SCRAP_STEEL, 8), s(ELECTRODE, 1)).at(1800, 0, 512)
                .power(240, 384).liquid(MOLTEN_STEEL, 864).out();
        process(TUBE_FURNACE, "reduce", s(IRON_CONCENTRATE, 6)).feed(HYDROGEN, 1000).at(1050, 0, 0)
                .power(240, 128).liquid(WATER, 500).out(s(REDUCED_IRON, 6));
        process(ARC_FURNACE, "steel", s(REDUCED_IRON, 6), s(ELECTRODE, 1)).at(1900, 0, 512)
                .power(300, 512).liquid(MOLTEN_STEEL, 1008).out();
        process(ARC_FURNACE, "graphite", s(CARBON_ROD, 4)).at(2600, 0, 512).power(400, 512).out(s(PURE_GRAPHITE, 2));
        process(SINTERING_FURNACE, "graphite", s(PURE_GRAPHITE, 1)).out(s(ELECTRODE, 2));
    }

    private static void cryogenics() {
        process(SYNTHESIS_TOWER, "ammonia").feed(NITROGEN, 250).second(HYDROGEN, 750)
                .at(700, 15_000_000, 0).power(240, 384).liquid(AMMONIA, 500).out();
        process(REACTOR, "urea").feed(AMMONIA, 500).second(CARBON_DIOXIDE, 250)
                .power(160, 64).liquid(WATER, 250).out(s(UREA, 2));
        process(REACTOR, "urea_fertilizer", s(UREA, 1)).feed(WATER, 250).out(s(FERTILIZER, 4));
        process(REACTOR, "urea_resin", s(UREA, 1)).feed(WOOD_TAR, 500).power(160, 64).out(s(RESIN, 2));
        process(REACTOR, "cooling", s(COMPRESSED_CELL, 1)).feed(AMMONIA, 500).out(s(COOLING_UNIT, 1));
        process(COLD_BOX, "air").feed(COMPRESSED_AIR, 2000).at(90, 0, 0)
                .power(320, 384).liquid(LIQUID_AIR, 2000).out();
        process(COLD_BOX, "nitrogen").feed(NITROGEN, 1000).at(77, 0, 0)
                .power(240, 384).liquid(LIQUID_NITROGEN, 1000).out();
        process(AIR_COLUMN, "air").feed(LIQUID_AIR, 2000).at(90, 0, 0).power(320, 256)
                .liquid(OXYGEN, 500).liquid(NITROGEN, 1400).liquid(ARGON, 100).out();
    }

    private static void hydrocarbons() {
        process(TUBE_FURNACE, "reform").feed(NAPHTHA, 400).at(820, 0, 0).power(240, 128)
                .liquid(REFORMATE, 300).liquid(HYDROGEN, 500).out();
        process(TUBE_FURNACE, "deep").feed(NAPHTHA, 800).second(STEAM, 500).at(1200, 0, 0)
                .power(360, 192).liquid(CRACKED_GAS, 1000).liquid(PYGAS, 300).out();
        process(DISTILLATION_COLUMN, "aromatics").feed(REFORMATE, 300).liquid(SOLVENT, 150).out(s(RESIN, 1));
        process(VACUUM_COLUMN, "vacuum").feed(HEAVY_OIL, 1000).at(650, 10_000, 0).power(320, 192)
                .liquid(VACUUM_OIL, 600).liquid(VACUUM_RESIDUE, 400).out();
        process(REACTOR, "dewax").feed(VACUUM_OIL, 600).second(SOLVENT, 100)
                .liquid(LUBRICANT, 600).out(s(PARAFFIN, 2));
        process(SYNTHESIS_TOWER, "hydrocrack").feed(VACUUM_OIL, 600).second(HYDROGEN, 500)
                .at(680, 10_000_000, 0).power(300, 256).liquid(DIESEL, 400).liquid(NAPHTHA, 200).out();
        process(COKE_OVEN, "residue").feed(VACUUM_RESIDUE, 400).liquid(LPG, 100).out(s(PETROLEUM_COKE, 2));
        crush(s(PETROLEUM_COKE, 1), s(CARBON_DUST, 4));
        process(REACTOR, "asphalt", s(Block.gravel, 4)).feed(VACUUM_RESIDUE, 400).out(s(INDUSTRIAL_CONCRETE, 4), s(INDUSTRIAL_CONCRETE, 4));
        process(STAMPING_PRESS, "wax", s(PARAFFIN, 1), s(PITCH, 1), s(Block.gravel, 4)).out(s(INDUSTRIAL_CONCRETE, 4), s(INDUSTRIAL_CONCRETE, 4));
        process(OLEFIN_COLUMN, "olefins").feed(CRACKED_GAS, 1000).at(200, 600_000, 0).power(320, 256)
                .liquid(ETHYLENE, 400).liquid(PROPYLENE, 300).liquid(BUTADIENE, 200).liquid(LPG, 100).out();
        process(ADSORBER, "hydrogen").feed(COKE_GAS, 1000).at(0, 800_000, 0).power(200, 96)
                .liquid(HYDROGEN, 500).liquid(TAIL_GAS, 500).out();

        process(GASIFIER, "coal", s(COAL_DUST, 2)).feed(STEAM, 500).at(1350, 0, 0)
                .power(240, 192).liquid(SYNGAS, 1000).out(s(SLAG, 1));
        process(GASIFIER, "wood", new ItemStack(Item.coal, 3, 1)).feed(STEAM, 500).at(1350, 0, 0)
                .power(240, 192).liquid(SYNGAS, 1000).out();
        process(SYNTHESIS_TOWER, "shift").feed(SYNGAS, 1000).second(WATER, 500).at(650, 800_000, 0)
                .power(180, 192).liquid(HYDROGEN, 1000).liquid(CARBON_DIOXIDE, 500).out();
        process(SYNTHESIS_TOWER, "methanol").feed(SYNGAS, 1000).at(520, 6_000_000, 0)
                .power(240, 256).liquid(METHANOL, 750).out();
        process(TUBE_FURNACE, "olefins").feed(METHANOL, 750).at(760, 0, 0)
                .power(200, 128).liquid(CRACKED_GAS, 500).liquid(WATER, 250).out();
        process(REACTOR, "rubber").feed(BUTADIENE, 200).out(s(RAW_RUBBER, 4));
        process(REACTOR, "pp").feed(PROPYLENE, 300).out(s(POLYPROPYLENE, 2));
        assemble("pp_frame", s(PRESSURE_FRAME, 4), s(POLYPROPYLENE, 2), s(STAINLESS_STEEL.plate, 2), s(basicMachineStructure, 1));
        process(STAMPING_PRESS, "plastic", s(POLYETHYLENE, 1)).out(s(rawPlastic, 1));
    }

    private static void precision() {
        process(STAMPING_PRESS, "board", s(RESIN, 1), s(POLYETHYLENE, 1), s(Block.glass, 2))
                .power(160, 64).out(s(INSULATING_BOARD, 4));
        process(COIL_WINDER, "precision", s(PURE_COPPER_INGOT, 2), s(MITHRIL_COPPER.wire, 2), s(PHENOLIC_INSULATOR, 2))
                .feed(NITROGEN, 250).power(240, 96).out(s(PRECISION_COIL, 2));
        process(ZONE_REFINER, "silicon", s(silicon, 4)).feed(ARGON, 100).at(1700, 0, 512)
                .power(480, 384).out(s(PURE_SILICON, 3));
        process(PRECISION_LATHE, "wafer", s(PURE_SILICON, 1), s(CUTTING_TOOL, 1))
                .feed(CUTTING_FLUID, 25).power(200, 96).out(s(WAFER, 4));
        process(PRECISION_WASHER, "clean_wafer", s(WAFER, 4)).feed(METHANOL, 125).second(ACID, 100)
                .power(120, 64).out(s(CLEAN_WAFER, 4));
        process(REACTOR, "gasket", s(INDUSTRIAL_SEAL, 4), s(POLYPROPYLENE, 2))
                .feed(BUTADIENE, 200).power(160, 64).out(s(VACUUM_GASKET, 4));
        process(CIRCUIT_FAB, "controller", s(CLEAN_WAFER, 4), s(INSULATING_BOARD, 4), s(PURE_COPPER_INGOT, 1),
                s(SOLDER, 2), s(RESISTOR, 4)).feed(ARGON, 100).at(0, 0, 512).power(320, 256).out(s(CONTROL_BOARD, 4));
        for (boolean titanium : new boolean[]{false, true}) {
            process(VACUUM_FURNACE, titanium ? "light" : "chamber",
                    titanium ? s(TITANIUM_PLATE, 2) : s(STAINLESS_STEEL.plate, 4),
                    s(ALUMINUM_PLATE, 2), s(VACUUM_GASKET, 2), s(PRECISION_SHAFT, 1)).feed(VACUUM_OIL, 100).at(1200, 100, 0)
                    .power(400, 512).out(s(VACUUM_CHAMBER, titanium ? 3 : 2));
        }
        assemble("sensors", s(SENSOR, 4), s(CONTROL_BOARD, 1), s(silverWire, 2));
        assemble("motors", s(electricMotor, 2), s(PRECISION_COIL, 1), s(IRON_CORE, 1), s(PRECISION_SHAFT, 1), s(BEARING, 1));
        process(SINTERING_FURNACE, "tungsten", s(tungstenDust, 2)).out(s(TUNGSTEN_BLANK, 1));
        process(VACUUM_FURNACE, "tungsten", s(TUNGSTEN_BLANK, 1)).at(2300, 100, 0)
                .power(400, 512).out(s(TUNGSTEN_ROD, 2));
        process(PRECISION_ASSEMBLER, "power_module", s(TUNGSTEN_ROD, 2), s(CONTROL_BOARD, 1), s(TRANSFORMER, 1),
                s(CERAMIC, 2), s(CAPACITOR_BANK, 1)).power(800, 128).out(s(POWER_MODULE, 1));
        process(CENTRIFUGE, "titanium", s(IRON_TAILINGS, 4)).feed(WATER, 500)
                .out(s(TITANIUM_CONCENTRATE, 2), s(Item.ingotIron, 2));
        process(REACTOR, "titanium", s(TITANIUM_CONCENTRATE, 2), s(CARBON_DUST, 1)).feed(CHLORINE, 500)
                .liquid(TITANIUM_CHLORIDE, 500).out();
        process(VACUUM_FURNACE, "titanium", s(ALUMINUM_INGOT, 1)).feed(TITANIUM_CHLORIDE, 500)
                .at(1250, 100, 0).power(300, 384).out(s(TITANIUM_PLATE, 2));
        process(WIRE_MILL, "precursor", s(PITCH, 2)).out(s(PRECURSOR_FIBER, 4));
        process(TUBE_FURNACE, "carbon", s(PRECURSOR_FIBER, 4)).feed(NITROGEN, 500)
                .at(1400, 0, 0).power(320, 192).out(s(CARBON_FIBER, 4));
        process(STAMPING_PRESS, "composite", s(CARBON_FIBER, 2), s(RESIN, 1)).out(s(COMPOSITE_PLATE, 2));
        assemble("composite_frame", s(PRECISION_FRAME, 4), s(basicMachineStructure, 1), s(ALUMINUM_PLATE, 2),
                s(COMPOSITE_PLATE, 1), s(BEARING_ALLOY.rod, 1), s(steelRod, 1));
        process(ZONE_REFINER, "sapphire", s(ALUMINA, 4)).feed(ARGON, 100)
                .at(2350, 0, 512).power(600, 512).out(s(SAPPHIRE, 2));
        process(PRECISION_ASSEMBLER, "press", s(ADAMANTIUM_TUNGSTEN.rod, 4), s(PRESSURE_UNIT, 2), s(PURE_STEEL_INGOT, 4))
                .power(800, 128).out(s(PRESSURE_DIE, 1));
        process(ARC_FURNACE, "diamond", s(PURE_GRAPHITE, 4), s(POWER_MODULE, 1), s(PRESSURE_DIE, 1))
                .at(2400, 0, 2048).power(1200, 1024).out(s(Item.diamond, 1));
    }

    private static void gravity() {
        process(PRECISION_ASSEMBLER, "casing", s(VACUUM_CHAMBER, 1), s(adamantiumPlate, 2),
                s(kineticMithrilPlate, 2), s(advancedMachineFrame, 1)).power(400, 128).out(s(graviticCasing, 4));
        process(PRECISION_ASSEMBLER, "coil", s(PRECISION_COIL, 2), s(kineticMithrilWire, 4),
                s(ceramicInsulator, 4)).power(400, 128).out(s(graviticCoil, 4));
        for (boolean sapphire : new boolean[]{false, true}) {
            process(PRECISION_ASSEMBLER, sapphire ? "sapphire_pole" : "pole", s(VACUUM_CHAMBER, 1),
                    s(CONTROL_BOARD, 1), s(kineticMithrilRod, 2), sapphire ? s(SAPPHIRE, 1) : s(Item.diamond, 1))
                    .power(400, 128).out(s(graviticFocalPole, 2));
        }
        process(PRECISION_ASSEMBLER, "pylon", s(PRECISION_COIL, 1), s(CONTROL_BOARD, 1), s(electricMotor, 2),
                s(PRESSURE_FRAME, 2)).power(600, 128).out(s(graviticPylonController, 2));
        process(PRECISION_ASSEMBLER, "collapser", s(VACUUM_CHAMBER, 1), s(CONTROL_BOARD, 2),
                s(TRANSFORMER, 1), s(PRECISION_FRAME, 2), s(PURE_STEEL_INGOT, 4)).power(1200, 128).out(s(graviticCollapserController, 1));
    }
}
