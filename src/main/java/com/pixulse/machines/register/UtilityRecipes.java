package com.pixulse.machines.register;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.ItemStack;

import java.util.List;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;
import static com.pixulse.machines.register.IndustrialRecipes.*;
import static com.pixulse.machines.register.MATEBlocks.*;
import static com.pixulse.machines.register.MATEItems.*;

final class UtilityRecipes {
    private UtilityRecipes() {}

    // mB per 4,000 RE in a simple gas generator. Hydrogen stays below the cost of water electrolysis.
    static int fuelDose(MATEFluid gas) {
        return switch (gas) {
            case BLAST_GAS -> 200;
            case TAIL_GAS -> 165;
            case BIOGAS -> 110;
            case COKE_GAS -> 80;
            case LPG -> 50;
            case HYDROGEN -> 500;
            default -> throw new IllegalArgumentException(gas.id());
        };
    }

    private static void build(IndustrialMachine machine, ItemStack... parts) {
        process(PRECISION_ASSEMBLER, machine.key, parts).power(800, 128).out(s(machine.controller, 1));
    }

    static void register() {
        assemble("steel_cabinet", s(STEEL_CABINET.controller, 1), s(steelPlate, 6), s(net.minecraft.Block.chest, 2), s(BOLT, 4), s(GEAR, 1));
        assemble("bulk_bin", s(BULK_BIN.controller, 1), s(steelPlate, 8), s(GEARBOX, 1), s(INDUSTRIAL_CONCRETE, 4));
        assemble("rack_warehouse", s(RACK_WAREHOUSE.controller, 1), s(STEEL_CABINET.controller, 2), s(electricMotor, 2), s(BEARING, 4), s(BELT, 4));
        assemble("stock_sensor", s(STOCK_SENSOR.controller, 1), s(SENSOR, 1), s(RELAY, 1), s(steelPlate, 2));
        build(TOWER_SILO, s(BULK_BIN.controller, 2), s(ALUMINUM_PLATE, 8), s(PRECISION_SHAFT, 2), s(SENSOR, 2));
        build(AUTO_WAREHOUSE, s(RACK_WAREHOUSE.controller, 2), s(ROBOT_MODULE, 1), s(PRECISION_SHAFT, 4), s(SENSOR, 4));
        build(FREIGHT_STATION, s(FREIGHT_SILO.controller, 2), s(electricMotor, 4), s(GEARBOX, 2), s(RELAY, 2));
        build(CONTAINER_DEPOT, s(FREIGHT_STATION.controller, 2), s(ALUMINUM_PLATE, 8), s(PRECISION_SHAFT, 4), s(CONTROL_BOARD, 1));
        build(STOCK_CENTER, s(DISPATCH_PANEL.controller, 1), s(CONTROL_BOARD, 4), s(PRECISION_COIL, 2), s(VACUUM_GASKET, 4));
        build(STOCK_TERMINAL, s(CONTROL_BOARD, 1), s(RELAY, 4), s(SENSOR, 2), s(ALUMINUM_PLATE, 2));
        build(TANK_FARM, s(BULK_TANK.controller, 4), s(ALUMINUM_PLATE, 8), s(VALVE, 4), s(ELECTRIC_PUMP, 2));
        build(GAS_SPHERE, s(GAS_HOLDER.controller, 4), s(PRESSURE_UNIT, 4), s(VALVE, 4), s(ALUMINUM_PLATE, 8));
        build(CRYO_TANK, s(BULK_TANK.controller, 2), s(INSULATION, 8), s(ALUMINUM_PLATE, 4), s(SENSOR, 4));
        build(FLUID_STATION, s(BULK_TANK.controller, 1), s(FREIGHT_SILO.controller, 1), s(ELECTRIC_PUMP, 4), s(VALVE, 4));
        process(PRECISION_ASSEMBLER, "rack_module", s(ALUMINUM_PLATE, 4), s(steelPlate, 4), s(BEARING, 4)).out(s(RACK_MODULE, 1));
        process(PRECISION_ASSEMBLER, "dense_module", s(RACK_MODULE, 2), s(PRECISION_SHAFT, 2), s(SENSOR, 1)).out(s(DENSE_MODULE, 1));
        process(PRECISION_ASSEMBLER, "robot_module", s(DENSE_MODULE, 2), s(electricMotor, 2), s(RELAY, 2), s(PRECISION_FRAME, 1)).out(s(ROBOT_MODULE, 1));
        assemble("bulk_pod", s(BULK_POD, 1), s(steelPlate, 6), s(BOLT, 4), s(HOUSING, 1));
        assemble("cargo_pod", s(CARGO_POD, 1), s(STEEL_CABINET.controller, 1), s(ALUMINUM_PLATE, 4), s(BOLT, 4));
        assemble("fluid_pod", s(FLUID_POD, 1), s(industrialTank, 2), s(VALVE, 2), s(INDUSTRIAL_SEAL, 2));
        assemble("link_card", s(LINK_CARD, 1), s(RELAY, 1), s(COPPER_BUSBAR, 1), s(INSULATION, 1));
        for (var gas : List.of(COKE_GAS, BLAST_GAS, LPG, BIOGAS, HYDROGEN, TAIL_GAS)) {
            int dose = fuelDose(gas);
            process(GAS_GENERATOR, gas == TAIL_GAS ? "tail" : gas.id()).feed(gas, dose).generate(50, 16000).out();
            process(GAS_TURBINE, gas.id()).feed(gas, dose * 7).generate(80, 102400).liquid(FLUE_GAS, 500).out();
        }
        // Five coke-gas doses plus two blast-gas doses. Keep the two fuel tanks separate.
        process(GAS_TURBINE, "steelworks").feed(COKE_GAS, 400).second(BLAST_GAS, 400)
                .generate(80, 102400).liquid(FLUE_GAS, 500).out();
        process(HEAT_RECOVERY, "recover").feed(FLUE_GAS, 500).second(DISTILLED_WATER, 250)
                .power(80, 0).liquid(STEAM, 250).out();
        process(HEAT_RECOVERY, "bushing", s(CERAMIC, 2), s(PHENOLIC_INSULATOR, 2))
                .feed(FLUE_GAS, 500).second(DISTILLED_WATER, 250)
                .power(80, 0).liquid(STEAM, 250).out(s(CERAMIC_BUSHING, 2));
        process(COOLING_TOWER, "prime").feed(DISTILLED_WATER, 1000).power(100, 32).liquid(LOOP_WATER, 1000).out();
        process(COOLING_TOWER, "return").feed(HOT_RETURN, 1000).power(40, 16).liquid(LOOP_WATER, 1000).out();
        process(BOILER, "preheat", s(COKE, 1)).feed(HOT_RETURN, 1000).power(160, 0).liquid(STEAM, 1000).out();
        process(SINTERING_FURNACE, "coke_electrode", s(COKE, 2), s(PITCH, 1))
                .power(240, 64).out(s(PITCH_ELECTRODE, 2));
        process(ARC_FURNACE, "coke_reduction", s(IRON_CONCENTRATE, 6), s(COKE, 2), s(ELECTRODE, 1))
                .at(1900, 0, 2048).power(200, 768).liquid(MOLTEN_STEEL, 864).out();
        assemble("capacitor_bank", s(CAPACITOR_BANK, 1), s(CAPACITOR_BOX.controller, 1), s(COPPER_BUSBAR, 2), s(BREAKER, 1));
        build(HYDRO_STATION, s(PRECISION_SHAFT, 2), s(PRECISION_COIL, 4), s(BREAKER_STACK, 1),
                s(CONTROL_BOARD, 1), s(VACUUM_GASKET, 2));
        build(PRESSURE_BOILER, s(BOILER.controller, 1), s(HEATING_CORE, 1), s(PRESSURE_UNIT, 1), s(VALVE, 4));
        build(HP_TURBINE, s(STEAM_TURBINE.controller, 1), s(PRECISION_SHAFT, 2), s(IMPELLER, 4),
                s(VACUUM_GASKET, 2), s(PRECISION_COIL, 2));
        build(DIESEL_ENGINE, s(ELECTRIC_PUMP, 2), s(PRECISION_SHAFT, 2), s(BATTERY_CABINET.controller, 1),
                s(PRECISION_COIL, 2), s(VACUUM_GASKET, 2), s(CERAMIC_BUSHING, 2));
        build(BULK_TANK, s(industrialTank, 4), s(PRESSURE_FRAME, 2), s(VALVE, 2), s(INDUSTRIAL_SEAL, 2));
        build(DISPATCH_PANEL, s(CONTROL_BOARD, 1), s(SENSOR, 2), s(RELAY, 2), s(MECHANICAL_FRAME, 1));
        assemble("freight_silo", s(FREIGHT_SILO.controller, 1), s(MECHANICAL_FRAME, 2), s(electricMotor, 1), s(BELT, 2));
        assemble("flare_stack", s(FLARE_STACK.controller, 1), s(THERMAL_FRAME, 2), s(VALVE, 2), s(HEATING_ELEMENT, 1));
        assemble("treatment_plant", s(TREATMENT_PLANT.controller, 1), s(PRESSURE_FRAME, 2), s(ELECTRIC_PUMP, 1), s(VALVE, 2));

        process(PRESSURE_BOILER, "coal", new ItemStack(net.minecraft.Item.coal, 2, 0))
                .feed(DISTILLED_WATER, 1000).power(80, 0).liquid(HP_STEAM, 1000).out();
        process(PRESSURE_BOILER, "coke", s(COKE, 1)).feed(DISTILLED_WATER, 800)
                .power(64, 0).liquid(HP_STEAM, 800).out();
        process(HP_TURBINE, "expand").feed(HP_STEAM, 1000).generate(80, 128000).liquid(EXHAUST_STEAM, 1000).out();
        process(DIESEL_ENGINE, "diesel").feed(DIESEL, 200).generate(80, 128000).liquid(FLUE_GAS, 500).out();
        for (var gas : List.of(COKE_GAS, BLAST_GAS, TAIL_GAS, FLUE_GAS, BIOGAS, HYDROGEN, LPG, CARBON_DIOXIDE))
            process(FLARE_STACK, "flare_" + gas.id()).feed(gas, 250).power(10, 0).out();
        process(TREATMENT_PLANT, "strip").feed(AMMONIA_WATER, 500).power(80, 32).liquid(WATER, 500).out(s(FERTILIZER, 2));
        process(TREATMENT_PLANT, "neutralise", s(QUICKLIME, 1)).feed(ACID, 500).power(100, 32).liquid(WATER, 500).out(s(SLAG, 1));
        process(TREATMENT_PLANT, "tar").feed(COAL_TAR, 500).power(100, 64).liquid(HEAVY_OIL, 100).out(s(PITCH, 1));
        process(TREATMENT_PLANT, "settle", s(SLAG, 4)).feed(WATER, 500).power(80, 32).liquid(WATER, 400).out(s(net.minecraft.Block.gravel, 2));
        process(PRECISION_ASSEMBLER, "enclosed_conveyor", s(BELT, 4), s(BEARING, 4),
                s(electricMotor, 1), s(ALUMINUM_PLATE, 4)).power(240, 96).out(s(conveyor, 8));
        build(STEP_UP, s(TRANSFORMER, 1), s(JUNCTION_BOX.controller, 1), s(COPPER_BUSBAR, 4), s(industrialBus, 1));
        build(GAS_HOLDER, s(PRESSURE_FRAME, 2), s(VALVE, 4), s(INDUSTRIAL_SEAL, 4), s(PRESSURE_UNIT, 1));
        build(COOLING_TOWER, s(ELECTRIC_PUMP, 2), s(IMPELLER, 2), s(VALVE, 2), s(PRESSURE_FRAME, 2));
        build(GAS_TURBINE, s(GAS_GENERATOR.controller, 1), s(PRECISION_SHAFT, 2), s(IMPELLER, 4),
                s(HEATING_CORE, 1), s(BATTERY_CABINET.controller, 1), s(BREAKER, 2));
        build(HEAT_RECOVERY, s(BOILER.controller, 1), s(HEATING_CORE, 1), s(VALVE, 4), s(THERMAL_FRAME, 2));
        process(PRECISION_ASSEMBLER, "hv_bus", s(industrialBus, 4), s(PURE_COPPER_INGOT, 4),
                s(ALUMINUM_PLATE, 4), s(POLYETHYLENE, 2), s(CERAMIC, 2)).feed(INSULATING_OIL, 250)
                .power(400, 128).out(s(highVoltageBus, 8));
        process(PRECISION_ASSEMBLER, "switchgear", s(CERAMIC_BUSHING, 2), s(BREAKER, 4),
                s(RELAY, 4), s(COPPER_BUSBAR, 4), s(CONTROL_BOARD, 1)).power(400, 128).out(s(BREAKER_STACK, 2));
        build(STORAGE_ARRAY, s(BATTERY_STATION.controller, 1), s(CAPACITOR_BANK, 2), s(CONTROL_BOARD, 2),
                s(POWER_MODULE, 1), s(highVoltageBus, 4));
        build(SUBSTATION, s(SWITCHBOARD.controller, 1), s(TRANSFORMER, 2), s(POWER_MODULE, 1),
                s(PRECISION_COIL, 4), s(BREAKER_STACK, 2), s(CONTROL_BOARD, 2), s(highVoltageBus, 4));
    }
}
