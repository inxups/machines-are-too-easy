package com.pixulse.machines.register;

import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import net.minecraft.Item;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;
import static com.pixulse.machines.register.IndustrialRecipes.*;
import static com.pixulse.machines.register.MATEBlocks.*;
import static com.pixulse.machines.register.MATEItems.*;

final class PowerRecipes {
    private PowerRecipes() {}

    static void register() {
        crush(s(LEAD_ORE, 4), s(LEAD_CRUSHED, 5));
        process(ORE_WASHER, "lead", s(LEAD_CRUSHED, 5)).feed(WATER, 500).out(s(LEAD_CONCENTRATE, 6));
        process(KILN, "lead", s(LEAD_CONCENTRATE, 2)).out(s(LEAD_INGOT, 2));
        process(ROLLING_MILL, "lead_plate", s(LEAD_INGOT, 1)).out(s(LEAD_PLATE, 1));
        process(KILN, "lead_oxide", s(LEAD_INGOT, 1)).feed(OXYGEN, 125).out(s(LEAD_OXIDE, 2));
        process(STAMPING_PRESS, "lead_grid", s(LEAD_PLATE, 1), s(LEAD_OXIDE, 1)).out(s(LEAD_GRID, 2));
        process(REACTOR, "sulfur_dioxide", s(SULFUR, 1)).feed(OXYGEN, 250).liquid(SULFUR_DIOXIDE, 500).out();
        process(REACTOR, "sulfur_trioxide").feed(SULFUR_DIOXIDE, 500).second(OXYGEN, 125)
                .liquid(SULFUR_TRIOXIDE, 500).out();
        process(REACTOR, "sulfuric_acid").feed(SULFUR_TRIOXIDE, 500).second(WATER, 500)
                .liquid(SULFURIC_ACID, 1000).out();
        process(REACTOR, "battery_acid").feed(SULFURIC_ACID, 250).second(DISTILLED_WATER, 750)
                .liquid(BATTERY_ACID, 1000).out();
        AssemblerRecipeRegistry.register(new AssemblerRecipe("lead_cell",
                ingredients(s(LEAD_GRID, 2), s(RUBBER_SHEET, 1), s(rawPlastic, 1)), BATTERY_ACID, 250,
                s(LEAD_CELL, 1), 200, 64));
        assemble("capacitor", s(CAPACITOR, 2), s(copperPlate, 2), s(tinPlate, 1), s(ceramicInsulator, 1));
        assemble("copper_busbar", s(COPPER_BUSBAR, 4), s(copperPlate, 2), s(copperRod, 2));
        assemble("relay", s(RELAY, 2), s(copperCoil, 1), s(steelPlate, 1), s(Item.redstone, 1));
        assemble("fuse", s(FUSE, 4), s(tinWire, 2), s(ceramicInsulator, 1));
        assemble("breaker", s(BREAKER, 2), s(FUSE, 2), s(RELAY, 1), s(COPPER_BUSBAR, 2));
        assemble("resistor_bank", s(RESISTOR_BANK, 1), s(HEATER_WIRE, 4), s(ceramicInsulator, 2), s(steelPlate, 1));
        assemble("battery_module", s(BATTERY_MODULE, 1), s(LEAD_CELL, 4), s(COPPER_BUSBAR, 2), s(steelPlate, 2));
        assemble("grid_in", s(GRID_IN, 2), s(powerInlet, 1), s(BREAKER, 1), s(COPPER_BUSBAR, 2));
        assemble("grid_out", s(GRID_OUT, 2), s(powerOutlet, 1), s(BREAKER, 1), s(COPPER_BUSBAR, 2));
        assemble("grid_probe", s(GRID_PROBE, 1), s(copperCoil, 1), s(Item.redstone, 1), s(brassPlate, 1), s(FUSE, 1));
        assemble("capacitor_box", s(CAPACITOR_BOX.controller, 1), s(CAPACITOR, 4), s(Item.redstone, 2), s(brassEnergyPipe, 1));
        assemble("battery_cabinet", s(BATTERY_CABINET.controller, 1), s(LEAD_CELL, 4), s(BREAKER, 1),
                s(MECHANICAL_FRAME, 1), s(COPPER_BUSBAR, 2));
        assemble("junction_box", s(JUNCTION_BOX.controller, 1), s(BREAKER, 2), s(COPPER_BUSBAR, 4), s(brassPlate, 2));
        assemble("power_meter", s(POWER_METER.controller, 1), s(GRID_PROBE, 1), s(RELAY, 1), s(COPPER_BUSBAR, 2));
        assemble("brake_box", s(BRAKE_BOX.controller, 1), s(RESISTOR_BANK, 2), s(THERMAL_FRAME, 1), s(RELAY, 1));
        assemble("battery_station", s(BATTERY_STATION.controller, 1), s(BATTERY_CABINET.controller, 1),
                s(PRESSURE_FRAME, 1), s(BREAKER, 4), s(PHENOLIC_INSULATOR, 4), s(REFINED_STEEL_PLATE, 2));
        assemble("switchboard", s(SWITCHBOARD.controller, 1), s(JUNCTION_BOX.controller, 1), s(POWER_METER.controller, 1),
                s(MECHANICAL_FRAME, 1), s(RELAY, 6), s(PHENOLIC_INSULATOR, 4), s(REFINED_STEEL_PLATE, 2));
    }
}
