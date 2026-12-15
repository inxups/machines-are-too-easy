package com.pixulse.machines.register;

import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.machine.gravitic.GraviticRecipe;
import com.pixulse.machines.machine.gravitic.GraviticRecipeRegistry;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import com.pixulse.machines.recipe.AnvilPlateRecipes;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import com.pixulse.machines.recipe.RefineryRecipe;
import com.pixulse.machines.recipe.RefineryRecipeRegistry;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.events.CraftingRecipeRegisterEvent;
import moddedmite.rustedironcore.api.event.events.SmeltingRecipeRegisterEvent;
import net.minecraft.Block;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.TileEntityFurnace;

import java.util.List;

final class MATERecipes {
    static void register() {
        Handlers.Crafting.register(MATERecipes::registerRecipes);
        Handlers.Smelting.register(MATERecipes::registerSmelting);
    }

    private static void registerRecipes(CraftingRecipeRegisterEvent event) {
        event.registerShapedRecipe(new ItemStack(MATEItems.ceramicInsulator, 2), true,
                "BSB", 'B', Item.brick, 'S', MATEItems.steelIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.basicMachineStructure, 2), true,
                "BSB", "SGS", "BSB", 'B', MATEItems.brassPlate, 'S', MATEItems.steelPlate, 'G', Block.glass);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.advancedMachineFrame), true,
                "KAK", "AMA", "KAK",
                'K', MATEItems.kineticMithrilPlate,
                'A', MATEItems.ancientMetalPlate,
                'M', MATEItems.electricMotor);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.refractoryBricks, 2), true, "BB", "BB", 'B', MATEItems.ceramicInsulator);
        event.registerShapedRecipe(new ItemStack(MATEItems.copperCoil, 2), true,
                "CCC", "SSS", "CCC",
                'C', MATEItems.copperRod,
                'S', MATEItems.steelRod);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.kineticFlywheel), true,
                "SPS", "CBC", "SPS", 'S', MATEItems.steelPlate, 'P', MATEItems.copperPlate,
                'C', MATEItems.copperCoil, 'B', MATEBlocks.heavyBearing);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.steelFlyweight, 2), true,
                "PPP", "SSS", "PPP", 'P', MATEItems.copperPlate, 'S', MATEItems.steelIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.flywheelShaft), true,
                "CSC", " I ", "CSC", 'C', MATEItems.copperPlate, 'S', MATEItems.steelRod, 'I', MATEItems.steelIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.heavyBearing, 2), true,
                "PSP", "C C", "PSP", 'P', MATEItems.steelPlate, 'C', Item.ingotCopper, 'S', MATEItems.steelRod);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.steelBeam, 2), true,
                "PPP", " R ", "PPP", 'P', MATEItems.steelPlate, 'R', MATEItems.steelRod);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.electromagneticCoil), true,
                "SSS", "CCC", "SSS", 'S', MATEItems.steelPlate, 'C', MATEItems.copperCoil);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.powerInlet), true,
                "RCR", "SPS", 'R', MATEItems.copperRod, 'C', MATEItems.copperCoil,
                'S', MATEItems.steelPlate, 'P', MATEItems.copperPlate);
        event.registerShapedRecipe(new ItemStack(MATEItems.rotor), true,
                "BSB", 'B', MATEItems.brassPlate, 'S', MATEItems.steelRod);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.waterWheel), true,
                " B ", "RFR", " W ", 'B', MATEItems.brassPlate, 'R', MATEItems.rotor,
                'F', MATEBlocks.basicMachineStructure, 'W', MATEItems.brassWire);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.wheelSpoke, 4), true,
                "SBS", 'S', MATEItems.steelRod, 'B', MATEItems.brassPlate);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.wheelPaddle, 4), true,
                "PPP", " R ", 'P', Block.planks, 'R', MATEItems.brassRod);
        event.registerShapedRecipe(new ItemStack(MATEItems.woolSail), true,
                "SW", " W", 'S', MATEItems.brassRod, 'W', Block.cloth);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.oilGeneratorController), true,
                "SRS", "MGM", "SFS", 'S', MATEItems.steelPlate, 'R', MATEItems.rotor,
                'M', MATEItems.electricMotor, 'G', MATEBlocks.generatorController,
                'F', MATEBlocks.advancedMachineFrame);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.generatorController), true,
                "IBI", "BRB", "IFI", 'I', MATEItems.ironPlate, 'B', MATEBlocks.refractoryBricks,
                'R', MATEItems.rotor, 'F', MATEBlocks.basicMachineStructure);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.powerOutlet), true,
                "ICI", "ASA", "IFI", 'I', MATEItems.ironPlate, 'C', MATEItems.brassWire,
                'A', MATEItems.ceramicInsulator, 'S', Item.ingotCopper, 'F', MATEBlocks.basicMachineStructure);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.industrialLamp), true,
                "IGI", "ACA", "IFI", 'I', MATEItems.ironPlate, 'G', Block.glass,
                'A', MATEItems.ceramicInsulator, 'C', MATEItems.brassWire, 'F', MATEBlocks.basicMachineStructure);
        event.registerShapedRecipe(new ItemStack(MATEItems.tinIngot), true,
                "###", "###", "###", '#', MATEItems.tinNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.tinNugget, 9), true, MATEItems.tinIngot);
        event.registerShapedRecipe(new ItemStack(MATEItems.brassIngot), true,
                "###", "###", "###", '#', MATEItems.brassNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.brassNugget, 9), true, MATEItems.brassIngot);
        event.registerShapedRecipe(new ItemStack(MATEItems.steelIngot), true,
                "###", "###", "###", '#', MATEItems.steelNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.steelNugget, 9), true, MATEItems.steelIngot);
        event.registerShapedRecipe(new ItemStack(MATEItems.kineticMithrilIngot), true,
                "###", "###", "###", '#', MATEItems.kineticMithrilNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.kineticMithrilNugget, 9), true,
                MATEItems.kineticMithrilIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.basicAlloyFurnace), true,
                "BBB", "AFA", "KIK",
                'B', Item.ingotCopper,
                'K', MATEItems.ironPlate,
                'I', Block.blockIron,
                'A', MATEItems.ancientMetalPlate,
                'F', Block.furnaceObsidianIdle);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.processingStation), true,
                "SBS", "WFC", "SBS",
                'S', Block.planks,
                'B', MATEItems.brassPlate,
                'C', Item.warHammerIron,
                'F', new ItemStack(Block.workbench, 1, 7),
                'W', Item.shears);        
        event.registerShapedRecipe(new ItemStack(MATEBlocks.assemblerController), true,
                "SBS", "CFC", "SWS",
                'S', MATEItems.steelPlate,
                'B', MATEItems.brassPlate,
                'C', MATEItems.copperCoil,
                'F', MATEBlocks.basicMachineStructure,
                'W', MATEBlocks.brassEnergyPipe);
        registerPipeRecipes(event);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.kineticMithrilFluidTank), true,
                "MIM", "IBI", "MIM",
                'M', MATEItems.kineticMithrilPlate, 'I', MATEItems.steelIngot, 'B', Block.glass);
        event.registerShapelessRecipe(new ItemStack(MATEBlocks.foundryController), true,
                MATEBlocks.basicMachineStructure, MATEBlocks.refractoryBricks, MATEItems.electricMotor,
                MATEBlocks.brassFluidPipe);
        for (IndustrialAlloy alloy : IndustrialAlloy.values()) {
            event.registerShapedRecipe(new ItemStack(alloy.ingot), true,
                    "###", "###", "###", '#', alloy.nugget);
            event.registerShapelessRecipe(new ItemStack(alloy.nugget, 9), true, alloy.ingot);
        }
        registerAlloyRecipes();
        registerProcessingRecipes();
        registerAssemblerRecipes();
        registerRefineryRecipes();
        registerGraviticPlaceholderCrafting(event);
        registerGraviticRecipes();
        IndustrialRecipes.register();
    }

    private static void registerPipeRecipes(CraftingRecipeRegisterEvent event) {
        event.registerShapedRecipe(new ItemStack(MATEItems.pipeWrench), true,
                "P P", " P ", " R ", 'P', MATEItems.ironPlate, 'R', MATEItems.ironRod);
        for (PipeBlock pipe : MATEBlocks.pipes()) {
            Item core = switch (pipe.medium()) {
                case ITEM -> pipe.mithril() ? MATEItems.kineticMithrilRod : MATEItems.brassRod;
                case FLUID -> pipe.mithril() ? MATEItems.kineticMithrilPlate : MATEItems.brassPlate;
                case ENERGY -> pipe.mithril() ? MATEItems.kineticMithrilWire : MATEItems.brassWire;
            };
            switch (pipe.medium()) {
                case ITEM -> event.registerShapedRecipe(new ItemStack(pipe, 4), true,
                        "CCC", "KH ", "CCC",
                        'C', MATEItems.ceramicInsulator, 'K', core, 'H', Block.hopperBlock);
                case FLUID -> event.registerShapedRecipe(new ItemStack(pipe, 4), true,
                        "CCC", "KB ", "CCC",
                        'C', MATEItems.ceramicInsulator, 'K', core, 'B', Item.bucketIronEmpty);
                case ENERGY -> event.registerShapedRecipe(new ItemStack(pipe, 4), true,
                        "CCC", "KKK", "CCC",
                        'C', MATEItems.ceramicInsulator, 'K', core);
            }
        }
    }

    private static void registerProcessingRecipes() {
        ProcessingRecipeRegistry.clear();
        AnvilPlateRecipes.clear();
        registerMetalSet("copper", Item.ingotCopper, MATEItems.copperPlate, null, MATEItems.copperRod);
        registerMetalSet("tin", MATEItems.tinIngot, MATEItems.tinPlate, MATEItems.tinWire, MATEItems.tinRod);
        registerMetalSet("silver", Item.ingotSilver, MATEItems.silverPlate, MATEItems.silverWire, MATEItems.silverRod);
        registerMetalSet("gold", Item.ingotGold, MATEItems.goldPlate, MATEItems.goldWire, MATEItems.goldRod);
        registerMetalSet("brass", MATEItems.brassIngot, MATEItems.brassPlate, MATEItems.brassWire, MATEItems.brassRod);
        registerMetalSet("iron", Item.ingotIron, MATEItems.ironPlate, MATEItems.ironWire, MATEItems.ironRod);
        registerMetalSet("ancient_metal", Item.ingotAncientMetal, MATEItems.ancientMetalPlate,
                MATEItems.ancientMetalWire, MATEItems.ancientMetalRod);
        registerMetalSet("mithril", Item.ingotMithril, MATEItems.mithrilPlate, MATEItems.mithrilWire,
                MATEItems.mithrilRod);
        registerMetalSet("adamantium", Item.ingotAdamantium, MATEItems.adamantiumPlate, MATEItems.adamantiumWire,
                MATEItems.adamantiumRod);
        registerMetalSet("steel", MATEItems.steelIngot, MATEItems.steelPlate, MATEItems.steelWire, MATEItems.steelRod);
        registerMetalSet("kinetic_mithril", MATEItems.kineticMithrilIngot, MATEItems.kineticMithrilPlate,
                MATEItems.kineticMithrilWire, MATEItems.kineticMithrilRod);
        for (IndustrialAlloy alloy : IndustrialAlloy.values()) {
            registerMetalSet(alloy.key, alloy.ingot, alloy.plate, alloy.wire, alloy.rod);
        }
    }

    private static void registerMetalSet(String metalKey, Item ingot, Item plate, Item wire, Item rod) {
        AnvilPlateRecipes.register(metalKey, ingot, plate, AnvilPlateRecipes.PLATE_CHANCE);
        int duration = ProcessingRecipeRegistry.durationTicksForIngot(ingot) * 10;
        ProcessingRecipeRegistry.register(
                new ProcessingRecipe(metalKey + "_plate", ingot, -1, 1, new ItemStack(plate, 1), duration));
        if (wire != null) {
            ProcessingRecipeRegistry.register(
                    new ProcessingRecipe(metalKey + "_wire", ingot, -1, 1, new ItemStack(wire, 4), duration));
        }
        ProcessingRecipeRegistry.register(
                new ProcessingRecipe(metalKey + "_rod", ingot, -1, 1, new ItemStack(rod, 2), duration));
    }

    private static void registerAlloyRecipes() {
        AlloyRecipeRegistry.clear();
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.ingotCopper, 3), new AlloyIngredient(MATEItems.tinIngot, 1)),
                new ItemStack(MATEItems.brassIngot, 3),
                1,
                BasicAlloyFurnaceTile.HEAT_LEVEL_LAVA,
                1200));
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.copperNugget, 3), new AlloyIngredient(MATEItems.tinNugget, 1)),
                new ItemStack(MATEItems.brassNugget, 3),
                1,
                BasicAlloyFurnaceTile.HEAT_LEVEL_MANTLE,
                130));
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.ingotIron, 4), new AlloyIngredient(Item.coal, 0, 1)),
                new ItemStack(MATEItems.steelIngot, 4),
                1,
                BasicAlloyFurnaceTile.HEAT_LEVEL_MANTLE,
                2000));
    }

    private static void registerAssemblerRecipes() {
        AssemblerRecipeRegistry.clear();
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "refinery_controller",
                List.of(
                        new AlloyIngredient(Item.getItem(MATEBlocks.basicMachineStructure), 1),
                        new AlloyIngredient(Item.getItem(Block.furnaceObsidianIdle), 1),
                        new AlloyIngredient(Item.warHammerAncientMetal, 1),
                        new AlloyIngredient(Item.getItem(MATEBlocks.brassFluidPipe), 1),
                        new AlloyIngredient(MATEItems.steelPlate, 4)),
                null,
                0,
                new ItemStack(MATEBlocks.refineryController),
                1000,
                16));
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "crusher",
                List.of(
                        new AlloyIngredient(Item.getItem(MATEBlocks.basicMachineStructure), 1),
                        new AlloyIngredient(MATEItems.steelPlate, 4),
                        new AlloyIngredient(MATEItems.electricMotor, 1),
                        new AlloyIngredient(Item.warHammerAncientMetal, 1)),
                null,
                0,
                new ItemStack(MATEBlocks.crusher),
                1000,
                10));
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "extractor_controller",
                List.of(
                        new AlloyIngredient(Item.getItem(MATEBlocks.advancedMachineFrame), 1),
                        new AlloyIngredient(MATEItems.steelPlate, 4),
                        new AlloyIngredient(MATEItems.electricMotor, 1)),
                null,
                0,
                new ItemStack(MATEBlocks.extractorController),
                1000,
                8));
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "electric_motor",
                List.of(
                        new AlloyIngredient(MATEItems.copperCoil, 2),
                        new AlloyIngredient(MATEItems.steelRod, 1),
                        new AlloyIngredient(MATEItems.brassPlate, 2),
                        new AlloyIngredient(Item.getItem(MATEBlocks.brassEnergyPipe), 2)),
                MATEFluid.REFINED_OIL,
                100,
                new ItemStack(MATEItems.electricMotor, 1),
                1200,
                12));
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "ceramic_insulator",
                List.of(new AlloyIngredient(Item.brick, 1), new AlloyIngredient(MATEItems.steelNugget, 1)),
                MATEFluid.WATER,
                150,
                new ItemStack(MATEItems.ceramicInsulator, 2),
                1000,
                4));
        AssemblerRecipeRegistry.register(new AssemblerRecipe(
                "work_block",
                List.of(
                        new AlloyIngredient(Item.getItem(MATEBlocks.advancedMachineFrame), 1),
                        new AlloyIngredient(MATEItems.steelPlate, 4),
                        new AlloyIngredient(Item.warHammerGold, 1),
                        new AlloyIngredient(Item.battleAxeGold, 1)),
                null,
                0,
                new ItemStack(MATEBlocks.workBlock),
                1000,
                12));
    }

    private static void registerRefineryRecipes() {
        RefineryRecipeRegistry.clear();
        RefineryRecipeRegistry.register(new RefineryRecipe(
                "refined_oil",
                MATEFluid.OIL,
                1_000,
                new ItemStack(MATEItems.oilResidue, 1),
                MATEFluid.REFINED_OIL,
                500,
                200,
                16));
    }

    private static void registerGraviticPlaceholderCrafting(CraftingRecipeRegisterEvent event) {
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticCasing, 4), true,
                "AOA", "KFK", "AOA",
                'A', MATEItems.adamantiumPlate,
                'O', Block.obsidian,
                'K', MATEItems.kineticMithrilPlate,
                'F', MATEBlocks.advancedMachineFrame);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticCoil, 2), true,
                "KWK", "SRS", "KWK",
                'K', MATEItems.kineticMithrilWire,
                'W', MATEItems.copperCoil,
                'S', MATEItems.silicon,
                'R', MATEItems.kineticMithrilRod);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticFocalPole), true,
                " A ", "KDK", "ACA",
                'A', MATEItems.adamantiumPlate,
                'K', MATEItems.kineticMithrilRod,
                'D', Item.diamond,
                'C', MATEBlocks.graviticCoil);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticEnergyHatch), true,
                "KPK", "CHC", "KPK",
                'K', MATEItems.kineticMithrilWire,
                'P', MATEItems.kineticMithrilPlate,
                'C', MATEItems.copperCoil,
                'H', MATEBlocks.graviticCasing);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticItemHatch), true,
                "SPS", "BHB", "SPS",
                'S', MATEItems.steelPlate,
                'P', MATEItems.rawPlastic,
                'B', Block.hopperBlock,
                'H', MATEBlocks.graviticCasing);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticFluidHatch), true,
                " P ", "THT", " P ",
                'P', MATEItems.kineticMithrilPlate,
                'T', MATEBlocks.kineticMithrilFluidTank,
                'H', MATEBlocks.graviticCasing);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticPylonController), true,
                "KPK", "EME", "AHA",
                'K', MATEItems.kineticMithrilPlate,
                'P', MATEBlocks.graviticFocalPole,
                'E', MATEBlocks.graviticCoil,
                'M', MATEItems.electricMotor,
                'A', MATEItems.adamantiumPlate,
                'H', MATEBlocks.graviticCasing);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.graviticCollapserController), true,
                "CPC", "DFD", "EME",
                'C', MATEBlocks.graviticCoil,
                'P', MATEBlocks.graviticFocalPole,
                'D', Item.diamond,
                'F', MATEBlocks.graviticCasing,
                'E', MATEItems.electricMotor,
                'M', MATEItems.kineticMithrilPlate);
    }

    private static void registerGraviticRecipes() {
        GraviticRecipeRegistry.clear();
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "press_steel_plates",
                List.of(new AlloyIngredient(MATEItems.steelIngot, 8)),
                MATEFluid.WATER,
                250,
                List.of(new ItemStack(MATEItems.steelPlate, 8)),
                GraviticTier.TIER_1,
                8_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "press_mithril_plates",
                List.of(new AlloyIngredient(Item.ingotMithril, 8)),
                MATEFluid.WATER,
                250,
                List.of(new ItemStack(MATEItems.mithrilPlate, 8)),
                GraviticTier.TIER_1,
                8_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "press_adamantium_plates",
                List.of(new AlloyIngredient(Item.ingotAdamantium, 8)),
                MATEFluid.WATER,
                250,
                List.of(new ItemStack(MATEItems.adamantiumPlate, 8)),
                GraviticTier.TIER_1,
                8_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "residue_diamond",
                List.of(
                        new AlloyIngredient(MATEItems.oilResidue, 16),
                        new AlloyIngredient(Item.coal, 0, 16)),
                MATEFluid.REFINED_OIL,
                500,
                List.of(new ItemStack(Item.diamond, 1)),
                GraviticTier.TIER_1,
                20_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "gravitic_link_card",
                List.of(
                        new AlloyIngredient(MATEItems.silicon, 1),
                        new AlloyIngredient(MATEItems.kineticMithrilWire, 2),
                        new AlloyIngredient(Item.redstone, 4)),
                MATEFluid.LIQUID_RUBBER,
                250,
                List.of(new ItemStack(MATEItems.graviticLinkCard, 1)),
                GraviticTier.TIER_1,
                12_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "gravitic_transmitter",
                List.of(
                        new AlloyIngredient(Item.getItem(MATEBlocks.advancedMachineFrame), 1),
                        new AlloyIngredient(MATEItems.kineticMithrilPlate, 2),
                        new AlloyIngredient(MATEItems.silicon, 4),
                        new AlloyIngredient(Item.redstone, 8)),
                MATEFluid.LIQUID_RUBBER,
                500,
                List.of(new ItemStack(MATEBlocks.graviticTransmitter, 1)),
                GraviticTier.TIER_1,
                35_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "gravitic_alloy_ingot",
                List.of(
                        new AlloyIngredient(Item.ingotAdamantium, 4),
                        new AlloyIngredient(MATEItems.kineticMithrilIngot, 4),
                        new AlloyIngredient(Item.getItem(Block.obsidian), 8)),
                MATEFluid.REFINED_OIL,
                1_000,
                List.of(new ItemStack(MATEItems.graviticAlloyIngot, 2)),
                GraviticTier.TIER_2,
                60_000));
        GraviticRecipeRegistry.register(new GraviticRecipe(
                "singularity_core",
                List.of(
                        new AlloyIngredient(MATEItems.graviticAlloyIngot, 4),
                        new AlloyIngredient(Item.diamond, 4),
                        new AlloyIngredient(MATEItems.kineticMithrilIngot, 16)),
                MATEFluid.LAVA,
                2_000,
                List.of(new ItemStack(MATEItems.singularityCore, 1)),
                GraviticTier.TIER_3,
                160_000));
    }

    private static void registerSmelting(SmeltingRecipeRegisterEvent event) {
        event.register(Item.getItem(MATEBlocks.tinOre), new ItemStack(MATEItems.tinIngot), 2);
        event.register(MATEItems.steelDust, new ItemStack(MATEItems.steelIngot), TileEntityFurnace.HEAT_LEVEL_COAL);
    }
}
