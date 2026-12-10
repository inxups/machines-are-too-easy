package com.pixulse.machines.register;

import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import com.pixulse.machines.recipe.AnvilPlateRecipes;
import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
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
        event.registerShapelessRecipe(new ItemStack(MATEItems.ceramicInsulator, 2), true, Item.brick);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.basicMachineStructure, 2), true,
                "BSB", "S S", "BSB", 'B', MATEItems.brassPlate, 'S', MATEItems.steelPlate);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.advancedMachineFrame), true,
                "KAK", "AMA", "KAK",
                'K', MATEItems.kineticMithrilPlate,
                'A', MATEItems.ancientMetalPlate,
                'M', MATEItems.electricMotor);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.refractoryBricks, 2), true, "BBB", "BBB", 'B', Item.brick);
        event.registerShapelessRecipe(new ItemStack(MATEBlocks.insulatedCopperCable), true,
                MATEBlocks.copperWire, MATEItems.ceramicInsulator);
        event.registerShapedRecipe(new ItemStack(MATEItems.copperCoil, 2), true,
                "CSC", "CSC", "CSC",
                'C', MATEBlocks.copperWire,
                'S', MATEItems.steelIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.generatorController), true,
                "IBI", "BCB", "IFI", 'I', MATEItems.ironPlate, 'B', MATEBlocks.refractoryBricks,
                'C', MATEBlocks.copperWire, 'F', MATEBlocks.basicMachineStructure);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.powerOutlet), true,
                "ICI", "ASA", "IFI", 'I', MATEItems.ironPlate, 'C', MATEBlocks.copperWire,
                'A', MATEItems.ceramicInsulator, 'S', Item.ingotCopper, 'F', MATEBlocks.basicMachineStructure);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.industrialLamp), true,
                "IGI", "ACA", "IFI", 'I', MATEItems.ironPlate, 'G', Block.glass,
                'A', MATEItems.ceramicInsulator, 'C', MATEBlocks.copperWire, 'F', MATEBlocks.basicMachineStructure);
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
                "BAB", "AFA", "BAB",
                'B', MATEBlocks.refractoryBricks,
                'A', Item.ingotAncientMetal,
                'F', Block.furnaceObsidianIdle);
        event.registerShapelessRecipe(new ItemStack(MATEBlocks.processingStation), true,
                new ItemStack(Block.workbench, 1, 7), Item.warHammerIron, Item.shears);
        registerAlloyRecipes();
        registerProcessingRecipes();
    }

    private static void registerProcessingRecipes() {
        ProcessingRecipeRegistry.clear();
        AnvilPlateRecipes.clear();
        registerMetalSet("copper", Item.ingotCopper, MATEItems.copperPlate, Item.getItem(MATEBlocks.copperWire),
                MATEItems.copperRod);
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
        AnvilPlateRecipes.register(metalKey, ingot, plate);
        int duration = ProcessingRecipeRegistry.durationTicksForIngot(ingot);
        ProcessingRecipeRegistry.register(
                new ProcessingRecipe(metalKey + "_plate", ingot, -1, 1, new ItemStack(plate, 1), duration));
        ProcessingRecipeRegistry.register(
                new ProcessingRecipe(metalKey + "_wire", ingot, -1, 1, new ItemStack(wire, 4), duration));
        ProcessingRecipeRegistry.register(
                new ProcessingRecipe(metalKey + "_rod", ingot, -1, 1, new ItemStack(rod, 2), duration));
    }

    private static void registerAlloyRecipes() {
        AlloyRecipeRegistry.clear();
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.ingotCopper, 3), new AlloyIngredient(MATEItems.tinIngot, 1)),
                new ItemStack(MATEItems.brassIngot, 4),
                1,
                TileEntityFurnace.HEAT_LEVEL_COAL,
                200));
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.copperNugget, 3), new AlloyIngredient(MATEItems.tinNugget, 1)),
                new ItemStack(MATEItems.brassNugget, 4),
                1,
                TileEntityFurnace.HEAT_LEVEL_COAL,
                60));
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.ingotIron, 4), new AlloyIngredient(Item.coal, 0, 1)),
                new ItemStack(MATEItems.steelIngot, 4),
                1,
                TileEntityFurnace.HEAT_LEVEL_COAL,
                200));
        AlloyRecipeRegistry.register(new AlloyRecipe(
                List.of(new AlloyIngredient(Item.ingotMithril, 1), new AlloyIngredient(Item.redstone, 4)),
                new ItemStack(MATEItems.kineticMithrilIngot, 1),
                1,
                TileEntityFurnace.HEAT_LEVEL_LAVA,
                200));
    }

    private static void registerSmelting(SmeltingRecipeRegisterEvent event) {
        event.register(Item.getItem(MATEBlocks.tinOre), new ItemStack(MATEItems.tinIngot), 2);
    }
}
