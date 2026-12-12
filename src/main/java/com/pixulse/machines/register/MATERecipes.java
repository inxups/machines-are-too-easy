package com.pixulse.machines.register;

import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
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
                'C', MATEItems.copperCoil,
                'S', MATEItems.steelRod);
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
        registerAlloyRecipes();
        registerProcessingRecipes();
        registerAssemblerRecipes();
        registerRefineryRecipes();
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

    private static void registerSmelting(SmeltingRecipeRegisterEvent event) {
        event.register(Item.getItem(MATEBlocks.tinOre), new ItemStack(MATEItems.tinIngot), 2);
        event.register(MATEItems.steelDust, new ItemStack(MATEItems.steelIngot), TileEntityFurnace.HEAT_LEVEL_COAL);
    }
}
