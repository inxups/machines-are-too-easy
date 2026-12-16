package com.pixulse.machines.register;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.foundry.FoundryTile;
import com.pixulse.machines.recipe.*;
import com.pixulse.machines.recipe.AssemblerRecipe.Volume;
import net.minecraft.Block;
import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialAlloy.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;
import static com.pixulse.machines.register.MATEBlocks.*;
import static com.pixulse.machines.register.MATEItems.*;

/** Batch sizes are explicit. The first liquid enters the controller, the second enters S. */
final class IndustrialRecipes {
    private IndustrialRecipes() {}

    static void register() {
        for (var machine : IndustrialMachine.values()) machine.recipes.clear();
        CrusherTile.RECIPES.clear();
        CrusherTile.RECIPES.add(CrusherTile.STEEL_DUST);
        FoundryTile.RECIPES.clear();
        FoundryTile.RECIPES.add(FoundryTile.KINETIC_MITHRIL);
        frames();
        controllers();
        minerals();
        metals();
        parts();
        chemistry();
        energy();
        HeavyIndustryRecipes.register();
        PowerRecipes.register();
        ExtremeRecipes.register();
        UtilityRecipes.register();
        for (var machine : IndustrialMachine.values()) {
            // Match the largest feed before its smaller variants during automatic selection.
            machine.recipes.sort(java.util.Comparator.comparingInt((AssemblerRecipe r) -> r.itemInputs().size())
                    .thenComparingInt(r -> r.secondary() == null ? 0 : r.secondary().amount())
                    .thenComparingInt(r -> r.itemInputs().stream().mapToInt(AlloyIngredient::count).sum()).reversed());
            if (machine.recipes.stream().anyMatch(r -> r.energyPerTick() > machine.inputLimit())) {
                throw new IllegalStateException("Insufficient input capacity for " + machine.key);
            }
            if (!machine.electrical() && machine.recipes.isEmpty()) throw new IllegalStateException(machine.key);
        }
        // Append after the normal programs so existing machines keep their default selection order.
        for (var shape : ProcessingRecipeRegistry.recipes()) {
            var charge = shape.outputCopy();
            charge.stackSize *= 3;
            process(SINTERING_FURNACE, "recycle_" + shape.id(), charge)
                    .power(200, 64).out(s(shape.inputItem(), 2 * shape.inputCount()));
        }
        validate("assembler", AssemblerRecipeRegistry.recipes());
        validate("foundry", FoundryTile.RECIPES);
        for (var machine : IndustrialMachine.values()) validate(machine.key, machine.recipes);
    }

    /** Test against actual MITE stack limits and the same match order as the server. */
    private static void validate(String machine, List<AssemblerRecipe> recipes) {
        if (recipes.size() >= com.pixulse.machines.machine.assembler.AssemblerContainer.STOCK)
            throw new IllegalStateException("Recipe selector overflow: " + machine);
        var ids = new java.util.HashSet<String>();
        for (var r : recipes) {
            String key = machine + "/" + r.id();
            if (!ids.add(r.id())) throw new IllegalStateException("Duplicate recipe " + key);
            ItemStack[] slots = new ItemStack[AssemblerRecipe.MAX_ITEM_INPUTS];
            int i = slots.length;
            for (var input : r.itemInputs()) {
                var stack = new ItemStack(input.item(), input.count(), Math.max(input.subtype(), 0));
                if (stack.stackSize > stack.getMaxStackSize()) throw new IllegalStateException("Oversized input " + key);
                slots[--i] = stack;
            }
            var feed = r.secondary();
            var match = AssemblerRecipeRegistry.findMatch(recipes, slots, r.fluidInput(), r.fluidAmount(),
                    feed == null ? null : feed.fluid(), feed == null ? 0 : feed.amount());
            if (match == null || match.recipe() != r) throw new IllegalStateException("Unreachable recipe " + key);
        }
    }

    private static void frames() {
        frame(MECHANICAL_FRAME, 2, s(BRONZE.plate, 4), s(steelRod, 2));
        frame(MECHANICAL_FRAME, 3, s(CAST_IRON.plate, 4), s(steelRod, 2));
        frame(MECHANICAL_FRAME, 4, s(ANCIENT_BRONZE.plate, 4), s(steelRod, 1));
        frame(CONDUCTIVE_FRAME, 3, s(SILVER_COPPER.wire, 4), s(SILICON_STEEL.plate, 2));
        frame(CONDUCTIVE_FRAME, 4, s(MITHRIL_COPPER.wire, 3), s(SILICON_STEEL.plate, 1));
        frame(THERMAL_FRAME, 4, s(HEAT_RESISTANT_STEEL.plate, 4), s(ceramicInsulator, 2));
        frame(THERMAL_FRAME, 3, s(NICHROME.wire, 4), s(ceramicInsulator, 2));
        frame(THERMAL_FRAME, 2, s(steelPlate, 4), s(Item.getItem(refractoryBricks), 2));
        frame(CHEMICAL_FRAME, 4, s(STAINLESS_STEEL.plate, 4), s(tinRod, 2));
        frame(CHEMICAL_FRAME, 2, s(CUPRONICKEL.plate, 4), s(tinRod, 2));
        frame(CHEMICAL_FRAME, 3, s(ALUMINUM_BRONZE.plate, 4), s(tinRod, 2));
        frame(PRESSURE_FRAME, 2, s(MANGANESE_STEEL.plate, 4), s(steelPlate, 2));
        frame(PRESSURE_FRAME, 4, s(CHROMOLY_STEEL.plate, 4), s(steelPlate, 1));
        frame(PRESSURE_FRAME, 4, s(ANCIENT_STEEL.plate, 4), s(steelPlate, 2));
        frame(PRESSURE_FRAME, 4, s(ADAMANTIUM_STEEL.plate, 2), s(steelPlate, 1));
        frame(PRECISION_FRAME, 2, s(DURALUMIN.plate, 4), s(BEARING_ALLOY.rod, 2));
        frame(PRECISION_FRAME, 4, s(MITHRIL_STEEL.plate, 4), s(BEARING_ALLOY.rod, 1));
        assemble("pressure_tanks", s(industrialTank, 3), s(PRESSURE_FRAME, 1), s(Block.glass, 3), s(WASHER, 3));
        // Glass-lined tanks let the press supply the first motor before the player owns mithril.
        assemble("lined_tank", s(industrialTank, 1), s(Block.glass, 4), s(tinPlate, 4), s(brassPlate, 2));
    }

    private static void frame(IndustrialPart frame, int amount, ItemStack skin, ItemStack strut) {
        String material = skin.getItem().getUnlocalizedName().replace('.', '_');
        // Preserve the saved recipe ID even when the frame output has been merged.
        assemble(frame.key + "_" + material, s(frame.current(), amount), s(basicMachineStructure, 1), skin, strut);
    }

    private static void controllers() {
        // The press and retort are deliberately operable before the first motor.
        assemble("induction_furnace", s(INDUCTION_FURNACE.controller, 1), s(basicMachineStructure, 1),
                s(copperCoil, 2), s(steelPlate, 4), s(ceramicInsulator, 2), s(brassEnergyPipe, 1));
        controller(OIL_PRESS, MECHANICAL_FRAME, BRONZE.rod, Item.flint);
        controller(RETORT, THERMAL_FRAME, brassPlate, Item.brick);
        controller(ORE_WASHER, MECHANICAL_FRAME, electricMotor, tinPlate);
        controller(CENTRIFUGE, MECHANICAL_FRAME, electricMotor, rotor);
        controller(PICKLING_VAT, PRESSURE_FRAME, ELECTRIC_PUMP.item, tinPlate);
        controller(COKE_OVEN, THERMAL_FRAME, steelPlate, Item.brick);
        controller(BLAST_FURNACE, THERMAL_FRAME, HEATING_ELEMENT.item, CAST_IRON.plate);
        controller(CONVERTER, PRESSURE_FRAME, VALVE.item, HEAT_RESISTANT_STEEL.plate);
        assemble(ALLOY_SMELTER.key, s(ALLOY_SMELTER.controller, 1), s(THERMAL_FRAME, 1), s(copperCoil, 1),
                s(electricMotor, 2), s(brassEnergyPipe, 1), s(HEAT_RESISTANT_STEEL.plate, 2));
        controller(ROLLING_MILL, MECHANICAL_FRAME, electricMotor, CAST_IRON.rod);
        controller(WIRE_MILL, MECHANICAL_FRAME, electricMotor, silverWire);
        controller(STAMPING_PRESS, MECHANICAL_FRAME, electricMotor, MANGANESE_STEEL.rod);
        controller(LATHE, MECHANICAL_FRAME, electricMotor, CHROMIUM_STEEL.rod);
        controller(MILLING_MACHINE, MECHANICAL_FRAME, electricMotor, CHROMIUM_STEEL.plate);
        controller(KILN, THERMAL_FRAME, steelRod, Item.brick);
        controller(SINTERING_FURNACE, THERMAL_FRAME, HEATING_ELEMENT.item, ceramicInsulator);
        controller(PUMPJACK, MECHANICAL_FRAME, ELECTRIC_PUMP.item, GEARBOX.item);
        controller(DESALTER, PRESSURE_FRAME, ELECTRIC_PUMP.item, ceramicInsulator);
        controller(DISTILLATION_COLUMN, THERMAL_FRAME, ELECTRIC_PUMP.item, CUPRONICKEL.plate);
        controller(ELECTROLYZER, MECHANICAL_FRAME, ELECTRODE.item, copperCoil);
        controller(REACTOR, PRESSURE_FRAME, electricMotor, Item.getItem(Block.glass));
        controller(FERMENTER, MECHANICAL_FRAME, tinPlate, Item.wheat);
        controller(COMPRESSOR, PRESSURE_FRAME, electricMotor, IMPELLER.item);
        controller(GAS_GENERATOR, MECHANICAL_FRAME, rotor, VALVE.item);
        controller(BOILER, PRESSURE_FRAME, VALVE.item, HEAT_RESISTANT_STEEL.rod);
        controller(STEAM_TURBINE, MECHANICAL_FRAME, IMPELLER.item, rotor);
        controller(CONDENSER, PRESSURE_FRAME, CUPRONICKEL.rod, copperPlate);
        controller(PRECISION_LATHE, PRECISION_FRAME, CUTTING_TOOL.item, GEARBOX.item);
        controller(COIL_WINDER, PRECISION_FRAME, electricMotor, copperCoil);
    }

    private static void controller(IndustrialMachine machine, IndustrialPart frame, Item drive, Item tool) {
        assemble(machine.key, s(machine.controller, 1), s(frame, 1), s(drive, 1), s(tool, 2), s(brassEnergyPipe, 1));
    }

    private static void minerals() {
        ore(Block.oreIron, IRON_CRUSHED, IRON_CONCENTRATE, IRON_TAILINGS, Item.ingotIron, nickelDust, manganeseDust);
        ore(Block.oreCopper, COPPER_CRUSHED, COPPER_CONCENTRATE, COPPER_TAILINGS, Item.ingotCopper, Item.silverNugget, Item.goldNugget);
        ore(tinOre, TIN_CRUSHED, TIN_CONCENTRATE, TIN_TAILINGS, tinIngot, zincDust, tungstenDust);
        ore(Block.oreSilver, SILVER_CRUSHED, SILVER_CONCENTRATE, SILVER_TAILINGS, Item.ingotSilver, molybdenumDust, Item.goldNugget);
        ore(Block.oreGold, GOLD_CRUSHED, GOLD_CONCENTRATE, GOLD_TAILINGS, Item.ingotGold, Item.silverNugget, Item.copperNugget);
        crush(s(Item.coal, 1), s(COAL_DUST, 1));
        crush(s(Block.sand, 2), s(QUARTZ_SAND, 1));
        crush(s(SULFUR_ORE, 1), s(SULFUR, 3));
        crush(s(CHROMITE, 1), s(chromiumDust, 2));
        crush(s(LATERITE, 1), s(nickelDust, 2));
        crush(s(Block.netherrack, 4), s(chromiumDust, 1));
        crush(s(Block.obsidian, 4), s(tungstenDust, 1));
        crush(s(Block.gravel, 4), s(manganeseDust, 1));
        process(CENTRIFUGE, "clay", s(Item.clay, 8)).out(s(aluminumDust, 1), s(KAOLIN, 1));
        process(ORE_WASHER, "limestone", s(Block.gravel, 4)).feed(WATER, 500).out(s(LIMESTONE, 1));
        process(ORE_WASHER, "quartz", s(Item.netherQuartz, 2)).feed(WATER, 250).out(s(silicon, 1));
        process(KILN, "lime", s(LIMESTONE, 2)).liquid(CARBON_DIOXIDE, 250).out(s(QUICKLIME, 2));
        process(KILN, "glass", s(QUARTZ_SAND, 1)).out(s(Block.glass, 2));
        process(KILN, "firebrick", s(Item.clay, 4), s(QUARTZ_SAND, 1)).out(s(refractoryBricks, 2));
        process(SINTERING_FURNACE, "ceramic", s(KAOLIN, 1)).out(s(CERAMIC, 2));
        process(SINTERING_FURNACE, "insulators", s(CERAMIC, 1)).out(s(ceramicInsulator, 4));
        process(KILN, "cement", s(SLAG, 2), s(QUICKLIME, 1)).out(s(CEMENT, 4));
        process(STAMPING_PRESS, "bricks", s(SLAG, 1)).out(s(SLAG_BRICKS, 4));
        process(REACTOR, "concrete", s(CEMENT, 1), s(Block.gravel, 2)).feed(WATER, 250).out(s(INDUSTRIAL_CONCRETE, 4));
    }

    private static void ore(Block ore, IndustrialPart crushed, IndustrialPart concentrate,
                            IndustrialPart tailings, Item metal, Item trace, Item rare) {
        crush(s(ore, 4), s(crushed, 5));
        process(KILN, crushed.key, s(crushed, 5)).out(s(metal, 5));
        process(ORE_WASHER, crushed.key, s(crushed, 5)).feed(WATER, 500)
                .out(s(concentrate, 6), s(trace, 1), s(tailings, 1));
        process(KILN, concentrate.key, s(concentrate, 6)).out(s(metal, 6));
        var recovery = process(CENTRIFUGE, tailings.key, s(tailings, 1));
        if (tailings == SILVER_TAILINGS) recovery.out(s(metal, 1), s(rare, 1), s(LEAD_CONCENTRATE, 2));
        else recovery.out(s(metal, 1), s(rare, 1));
        process(PICKLING_VAT, concentrate.key, s(concentrate, 6)).feed(ACID, 250).out(s(metal, 7));
    }

    static void crush(ItemStack input, ItemStack result) {
        if (input.stackSize > input.getMaxStackSize() || result.stackSize > result.getMaxStackSize()) {
            throw new IllegalStateException("Invalid crusher batch " + input.getItem().getUnlocalizedName());
        }
        CrusherTile.RECIPES.add(new ProcessingRecipe("crush_" + input.getItem().getUnlocalizedName().replace('.', '_'),
                input.getItem(), input.getItem() == Item.coal ? 0 : -1, input.stackSize, result, 100));
    }

    private static void metals() {
        AlloyRecipeRegistry.register(new AlloyRecipe(List.of(new AlloyIngredient(Item.ingotIron, 4),
                new AlloyIngredient(Item.coal, 1, 2)), s(steelIngot, 4), 1, 2, 2400));
        AlloyRecipeRegistry.register(new AlloyRecipe(List.of(new AlloyIngredient(Item.ingotIron, 6),
                new AlloyIngredient(COKE.item, 1)), s(steelIngot, 6), 1, 2, 1200));
        process(ALLOY_SMELTER, "steel", s(IRON_CONCENTRATE, 6), s(COKE, 1))
                .power(200, 64).liquid(MOLTEN_STEEL, 864).out();
        process(BLAST_FURNACE, "pig_iron", s(IRON_CONCENTRATE, 6), s(COKE, 2), s(QUICKLIME, 1))
                .power(200, 48).liquid(MOLTEN_IRON, 1008).liquid(BLAST_GAS, 1000).out(s(SLAG, 2));
        process(CONVERTER, "steel").feed(MOLTEN_IRON, 1008).second(OXYGEN, 250)
                .liquid(MOLTEN_REFINED_STEEL, 1008).out(s(SLAG, 1));
        cast(MOLTEN_REFINED_STEEL, REFINED_STEEL_INGOT.item);
        castPlate("refined_plate", MOLTEN_REFINED_STEEL, REFINED_STEEL_PLATE.item);
        castRod("refined_rod", MOLTEN_REFINED_STEEL, REFINED_STEEL_ROD.item);
        cast(MOLTEN_IRON, PIG_IRON.item);
        castPlate("cast_plate", MOLTEN_STEEL, steelPlate);
        castRod("cast_rod", MOLTEN_STEEL, steelRod);
        cast(MOLTEN_STEEL, steelIngot);
        process(ALLOY_SMELTER, "remelt", s(PIG_IRON, 1)).liquid(MOLTEN_IRON, 144).out();
        IndustrialAlloyRecipes.register();
        cast(MOLTEN_BRASS, brassIngot);
        castPlate("cast_stainless_plate", MOLTEN_STAINLESS_STEEL, STAINLESS_STEEL.plate);
        castRod("cast_stainless_rod", MOLTEN_STAINLESS_STEEL, STAINLESS_STEEL.rod);
        castPlate("cast_mithril_steel_plate", MOLTEN_MITHRIL_STEEL, MITHRIL_STEEL.plate);
        castPlate("cast_adamantium_steel_plate", MOLTEN_ADAMANTIUM_STEEL, ADAMANTIUM_STEEL.plate);
        castRod("cast_adamantium_tungsten_rod", MOLTEN_ADAMANTIUM_TUNGSTEN, ADAMANTIUM_TUNGSTEN.rod);
        for (var alloy : IndustrialAlloy.values()) {
            cast(MATEFluid.byId("molten_" + alloy.key), alloy.ingot);
        }
        process(ALLOY_SMELTER, "stainless_liquid", s(chromiumDust, 1), s(nickelDust, 1))
                .feed(MOLTEN_STEEL, 576).power(160, 96).liquid(MOLTEN_STAINLESS_STEEL, 576).out();
        process(ALLOY_SMELTER, "stainless_direct", s(steelIngot, 4), s(chromiumDust, 1), s(nickelDust, 1))
                .power(320, 112).liquid(MOLTEN_STAINLESS_STEEL, 576).out();
        for (var r : ProcessingRecipeRegistry.recipes()) {
            var machine = r.id().endsWith("_plate") ? ROLLING_MILL : r.id().endsWith("_wire") ? WIRE_MILL : LATHE;
            process(machine, r.id(), s(r.inputItem(), r.inputCount())).power(60, 32).out(r.outputCopy());
        }
    }

    private static void cast(MATEFluid metal, Item ingot) {
        FoundryTile.RECIPES.add(new AssemblerRecipe(metal.id(), List.of(), metal, 144, s(ingot, 1), 40, 32));
    }

    private static void castPlate(String id, MATEFluid metal, Item plate) {
        FoundryTile.RECIPES.add(new AssemblerRecipe(id, ingredients(s(QUARTZ_SAND, 1)),
                metal, 576, s(plate, 4), 80, 32));
    }

    private static void castRod(String id, MATEFluid metal, Item rod) {
        FoundryTile.RECIPES.add(new AssemblerRecipe(id, ingredients(s(Item.clay, 1)),
                metal, 288, s(rod, 4), 60, 32));
    }

    private static void parts() {
        process(STAMPING_PRESS, "gear_blank", s(BRONZE.plate, 1)).out(s(GEAR_BLANK, 2));
        process(MILLING_MACHINE, "gear", s(GEAR_BLANK, 1)).out(s(GEAR, 1));
        process(MILLING_MACHINE, "ancient_gear", s(ANCIENT_BRONZE.plate, 1)).out(s(GEAR, 4));
        process(LATHE, "shaft", s(steelRod, 1)).out(s(SHAFT, 1));
        process(LATHE, "bolt", s(ironRod, 1)).out(s(BOLT, 4));
        process(LATHE, "bearing", s(BEARING_ALLOY.rod, 1), s(steelRod, 1)).out(s(BEARING, 2));
        process(STAMPING_PRESS, "washer", s(steelPlate, 1)).out(s(WASHER, 6));
        process(STAMPING_PRESS, "housing", s(CAST_IRON.plate, 2)).out(s(HOUSING, 1));
        process(WIRE_MILL, "spring", s(SPRING_STEEL.wire, 2)).out(s(SPRING, 1));
        process(WIRE_MILL, "heater_wire", s(NICHROME.wire, 1)).out(s(HEATER_WIRE, 1));
        process(WIRE_MILL, "solder", s(FUSIBLE_ALLOY.rod, 1)).out(s(SOLDER, 4));
        process(MILLING_MACHINE, "impeller", s(ALUMINUM_BRONZE.plate, 2)).out(s(IMPELLER, 1));
        process(MILLING_MACHINE, "light_impeller", s(DURALUMIN.plate, 2)).out(s(IMPELLER, 1));
        process(STAMPING_PRESS, "core", s(SILICON_STEEL.plate, 2)).out(s(IRON_CORE, 1));
        process(MILLING_MACHINE, "tool", s(HARDENED_TOOL_STEEL, 1)).out(s(CUTTING_TOOL, 2));
        process(MILLING_MACHINE, "hard_tool", s(ADAMANTIUM_TUNGSTEN.rod, 1)).out(s(CUTTING_TOOL, 6));
        process(COIL_WINDER, "coil", s(copperRod, 2), s(INSULATION, 1)).out(s(copperCoil, 2));
        process(COIL_WINDER, "resistor", s(CONSTANTAN.wire, 1), s(CERAMIC, 1)).out(s(RESISTOR, 4));
        process(PRECISION_LATHE, "shaft", s(QUENCHED_ROD, 1)).feed(INDUSTRIAL_LUBRICANT, 25).out(s(PRECISION_SHAFT, 1));

        assemble("heater", s(HEATING_ELEMENT, 1), s(HEATER_WIRE, 2), s(ceramicInsulator, 2));
        assemble("sensor", s(SENSOR, 1), s(RESISTOR, 1), s(SOLDER, 1), s(silverWire, 1), s(PHENOLIC_INSULATOR, 1));
        assemble("valve", s(VALVE, 1), s(SPRING, 1), s(SEAL, 1), s(HOUSING, 1));
        assemble("gearbox", s(GEARBOX, 1), s(GEAR, 2), s(BEARING, 2), s(BELT, 1), s(HOUSING, 1));
        assemble("pump", s(ELECTRIC_PUMP, 1), s(electricMotor, 1), s(IMPELLER, 1), s(SEAL, 1), s(BOLT, 2));
        assemble("modular_motor", s(electricMotor, 1), s(IRON_CORE, 1), s(copperCoil, 1), s(SHAFT, 1), s(BEARING, 1));
        for (var oil : List.of(PLANT_OIL, LUBRICANT)) {
            AssemblerRecipeRegistry.register(new AssemblerRecipe("motor_" + oil.id(),
                    ingredients(s(copperCoil, 2), s(steelRod, 1), s(brassPlate, 2), s(brassEnergyPipe, 2)),
                    oil, oil == PLANT_OIL ? 200 : 50, s(electricMotor, 1), 1200, 48));
        }
        process(PRECISION_ASSEMBLER, "advanced_frame", s(kineticMithrilPlate, 2), s(PRECISION_FRAME, 1),
                s(electricMotor, 1), s(PRECISION_SHAFT, 1)).out(s(advancedMachineFrame, 1));
    }

    private static void chemistry() {
        process(COKE_OVEN, "coking", s(COAL_DUST, 4)).power(400, 32)
                .liquid(COAL_TAR, 500).liquid(COKE_GAS, 1000).liquid(AMMONIA_WATER, 250).out(s(COKE, 2));
        process(RETORT, "wood", s(Block.wood, 4)).power(300, 24)
                .liquid(WOOD_TAR, 250).liquid(WOOD_VINEGAR, 250).out(new ItemStack(Item.coal, 4, 1));
        process(DISTILLATION_COLUMN, "tar").feed(COAL_TAR, 1000)
                .liquid(HEAVY_OIL, 300).liquid(SOLVENT, 200).liquid(PHENOL_FRACTION, 250).out(s(PITCH, 2), s(RESIN, 1));
        process(REACTOR, "wood_resin").feed(WOOD_TAR, 500).out(s(RESIN, 1));
        process(REACTOR, "wood_acid").feed(WOOD_VINEGAR, 500).liquid(ACID, 100).out();
        process(REACTOR, "scrub", s(QUICKLIME, 1)).feed(COKE_GAS, 500).out(s(SULFUR, 1));
        process(REACTOR, "fertilizer").feed(AMMONIA_WATER, 250).out(s(FERTILIZER, 2));
        process(REACTOR, "organic", s(OIL_CAKE, 1)).feed(CARBON_DIOXIDE, 250).out(s(Item.manure, 2));
        process(REACTOR, "manure", s(FERTILIZER, 1)).feed(WATER, 250).out(s(Item.manure, 3));
        process(REACTOR, "plastic", s(RESIN, 1)).feed(SOLVENT, 100).out(s(rawPlastic, 1));
        process(REACTOR, "bitumen", s(PITCH, 1), s(Block.gravel, 4)).out(s(INDUSTRIAL_CONCRETE, 4));
        process(PUMPJACK, "pump").source(oil.still()).power(160, 48).liquid(SALINE_CRUDE, 1000).out();
        process(DESALTER, "desalt").feed(SALINE_CRUDE, 1000).liquid(CLEAN_OIL, 1000).out();
        process(DISTILLATION_COLUMN, "crude").feed(CLEAN_OIL, 1000).power(300, 96)
                .liquid(HEAVY_OIL, 250).liquid(DIESEL, 300).liquid(KEROSENE, 150)
                .liquid(NAPHTHA, 200).liquid(LPG, 100).out();
        process(REACTOR, "solvent").feed(NAPHTHA, 250).liquid(SOLVENT, 200).out();
        process(REACTOR, "mineral_oil").feed(HEAVY_OIL, 250).liquid(LUBRICANT, 125).out(s(oilResidue, 1));
        process(REACTOR, "vegetable_oil").feed(PLANT_OIL, 250).liquid(LUBRICANT, 125).out();
        process(REACTOR, "brine", s(ROCK_SALT, 1)).feed(WATER, 1000).liquid(BRINE, 1000).out();
        process(CONDENSER, "evaporation").feed(WATER, 4000).power(400, 64).liquid(BRINE, 250).out();
        process(ELECTROLYZER, "salt").feed(BRINE, 1000).power(400, 96)
                .liquid(HYDROGEN, 500).liquid(CHLORINE, 500).out(s(CAUSTIC_SODA, 2));
        process(ELECTROLYZER, "water").feed(WATER, 750).power(400, 96)
                .liquid(HYDROGEN, 500).liquid(OXYGEN, 250).out();
        process(REACTOR, "acid").feed(HYDROGEN, 250).second(CHLORINE, 250).liquid(ACID, 500).out();
        process(REACTOR, "alumina", s(BAUXITE, 2), s(CAUSTIC_SODA, 1)).feed(WATER, 250).out(s(aluminumDust, 3));
        process(OIL_PRESS, "seed", s(Item.seeds, 4)).liquid(PLANT_OIL, 250).out(s(OIL_CAKE, 1));
        process(OIL_PRESS, "pumpkin", s(Item.pumpkinSeeds, 2)).liquid(PLANT_OIL, 250).out(s(OIL_CAKE, 1));
        process(FERMENTER, "ethanol", s(Item.wheat, 4)).feed(WATER, 500)
                .liquid(ETHANOL, 250).liquid(CARBON_DIOXIDE, 250).out();
        process(FERMENTER, "biogas", s(Item.rottenFlesh, 2)).feed(WATER, 250)
                .liquid(BIOGAS, 500).out(s(Item.manure, 1));
        process(REACTOR, "wash", s(CAUSTIC_SODA, 1), s(SLAG, 1)).feed(WATER, 500).out(s(QUICKLIME, 1));
        process(REACTOR, "coagulate").feed(LIQUID_RUBBER, 250).out(s(RAW_RUBBER, 1));
        // Accessible before the mithril extractor, at a higher wood cost.
        process(OIL_PRESS, "latex", s(Block.wood, 4)).liquid(LIQUID_RUBBER, 250).out();
        process(REACTOR, "cure", s(RAW_RUBBER, 2), s(SULFUR, 1)).out(s(RUBBER_SHEET, 2));
        process(STAMPING_PRESS, "seal", s(RUBBER_SHEET, 1)).out(s(SEAL, 4));
        process(ROLLING_MILL, "belt", s(RUBBER_SHEET, 2)).out(s(BELT, 2));
        process(WIRE_MILL, "insulation", s(RUBBER_SHEET, 1)).out(s(INSULATION, 4));
        process(MILLING_MACHINE, "recycle", s(BELT, 2)).out(s(RAW_RUBBER, 1));
    }

    private static void energy() {
        crush(s(COKE, 1), s(CARBON_DUST, 3));
        crush(s(oilResidue, 1), s(CARBON_DUST, 1));
        process(MILLING_MACHINE, "charcoal", new ItemStack(Item.coal, 1, 1)).out(s(CARBON_DUST, 2));
        process(STAMPING_PRESS, "carbon", s(CARBON_DUST, 2)).out(s(CARBON_ROD, 1));
        process(SINTERING_FURNACE, "electrode", s(CARBON_ROD, 2)).out(s(ELECTRODE, 1));
        process(COMPRESSOR, "air").power(100, 64).liquid(COMPRESSED_AIR, 500).out();
        process(REACTOR, "bottle", s(steelPlate, 1), s(VALVE, 1)).feed(COMPRESSED_AIR, 1000).out(s(COMPRESSED_CELL, 1));
        for (var water : List.of(WATER, DISTILLED_WATER)) {
            String prefix = water == WATER ? "" : "return_";
            process(BOILER, prefix + "coke", s(COKE, 1)).feed(water, 750).power(160, 0).liquid(STEAM, 750).out();
            process(BOILER, prefix + "coal", s(Item.coal, 1)).feed(water, 500).power(160, 0).liquid(STEAM, 500).out();
            for (var fluid : List.of(HEAVY_OIL, COKE_GAS, BLAST_GAS, BIOGAS)) {
                process(BOILER, prefix + fluid.id()).feed(water, 1000).second(fluid, fluid == HEAVY_OIL ? 250 : 8 * UtilityRecipes.fuelDose(fluid))
                        .power(200, 0).liquid(STEAM, 1000).out();
            }
        }
        process(STEAM_TURBINE, "turbine").feed(STEAM, 250).generate(80, 32000).liquid(EXHAUST_STEAM, 250).out();
        process(CONDENSER, "condense").feed(EXHAUST_STEAM, 250).power(40, 16).liquid(DISTILLED_WATER, 250).out();
        process(KILN, "steam_heat", s(Item.clay, 2)).feed(STEAM, 250).power(60, 0).out(s(Item.brick, 2));
    }

    static ItemStack s(Item item, int count) { return new ItemStack(item, count); }
    static ItemStack s(Block block, int count) { return new ItemStack(block, count); }
    static ItemStack s(IndustrialPart part, int count) { return s(part.item, count); }

    static List<AlloyIngredient> ingredients(ItemStack... stacks) {
        List<AlloyIngredient> inputs = new ArrayList<>();
        for (var stack : stacks) {
            var item = stack.getItem();
            inputs.add(new AlloyIngredient(item, item == Item.coal ? stack.getItemSubtype() : -1, stack.stackSize));
        }
        return inputs;
    }

    static void assemble(String id, ItemStack result, ItemStack... items) {
        AssemblerRecipeRegistry.register(new AssemblerRecipe(id, ingredients(items), null, 0, result, 240, 48));
    }

    static Batch process(IndustrialMachine machine, String id, ItemStack... inputs) {
        return new Batch(machine, id, ingredients(inputs));
    }

    static final class Batch {
        private final IndustrialMachine machine;
        private final String id;
        private final List<AlloyIngredient> inputs;
        private final List<Volume> outputs = new ArrayList<>();
        private Volume feed, second;
        private int ticks = 120, rate = 32, generated;
        private Block source;
        private AssemblerRecipe.Conditions conditions = AssemblerRecipe.Conditions.NONE;

        Batch at(int kelvin, int pascal, int volts) {
            conditions = new AssemblerRecipe.Conditions(kelvin, pascal, Math.max(volts, machine.supplyVoltage() > 128 ? machine.supplyVoltage() : 0));
            return this;
        }

        Batch(IndustrialMachine machine, String id, List<AlloyIngredient> inputs) {
            this.machine = machine;
            this.id = id;
            this.inputs = inputs;
        }

        Batch power(int ticks, int rate) { this.ticks = ticks; this.rate = rate; return this; }
        Batch generate(int ticks, int amount) { generated = amount; return power(ticks, 0); }
        Batch source(Block block) { source = block; return this; }
        Batch feed(MATEFluid f, int mb) { feed = new Volume(f, mb); return this; }
        Batch second(MATEFluid f, int mb) { second = new Volume(f, mb); return this; }
        Batch liquid(MATEFluid f, int mb) { outputs.add(new Volume(f, mb)); return this; }

        void out(ItemStack... products) {
            if (second != null && machine.port('S') == null || !outputs.isEmpty()
                    && machine.port((char) ('0' + outputs.size())) == null) {
                throw new IllegalStateException("Missing tank in " + machine.key + "/" + id);
            }
            machine.recipes.add(new AssemblerRecipe(id, inputs, feed == null ? null : feed.fluid(),
                    feed == null ? 0 : feed.amount(), second, List.of(products), outputs, ticks, rate, generated, source, null, conditions));
        }
    }
}
