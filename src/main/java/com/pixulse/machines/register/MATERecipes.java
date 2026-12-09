package com.pixulse.machines.register;

import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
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
        event.registerShapelessRecipe(new ItemStack(MATEBlocks.copperWire, 4), true, Item.ingotCopper);
        event.registerShapelessRecipe(new ItemStack(MATEItems.ironPlate), true, Item.ingotIron);
        event.registerShapelessRecipe(new ItemStack(MATEItems.ceramicInsulator, 2), true, Item.brick);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.ironFrame, 4), true, " I ", "I I", " I ", 'I',
                MATEItems.ironPlate);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.refractoryBricks, 2), true, "BBB", "BBB", 'B', Item.brick);
        event.registerShapelessRecipe(new ItemStack(MATEBlocks.insulatedCopperCable), true,
                MATEBlocks.copperWire, MATEItems.ceramicInsulator);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.generatorController), true,
                "IBI", "BCB", "IFI", 'I', MATEItems.ironPlate, 'B', MATEBlocks.refractoryBricks,
                'C', MATEBlocks.copperWire, 'F', MATEBlocks.ironFrame);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.powerOutlet), true,
                "ICI", "ASA", "IFI", 'I', MATEItems.ironPlate, 'C', MATEBlocks.copperWire,
                'A', MATEItems.ceramicInsulator, 'S', Item.ingotCopper, 'F', MATEBlocks.ironFrame);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.industrialLamp), true,
                "IGI", "ACA", "IFI", 'I', MATEItems.ironPlate, 'G', Block.glass,
                'A', MATEItems.ceramicInsulator, 'C', MATEBlocks.copperWire, 'F', MATEBlocks.ironFrame);
        event.registerShapedRecipe(new ItemStack(MATEItems.tinIngot), true,
                "###", "###", "###", '#', MATEItems.tinNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.tinNugget, 9), true, MATEItems.tinIngot);
        event.registerShapedRecipe(new ItemStack(MATEItems.brassIngot), true,
                "###", "###", "###", '#', MATEItems.brassNugget);
        event.registerShapelessRecipe(new ItemStack(MATEItems.brassNugget, 9), true, MATEItems.brassIngot);
        event.registerShapedRecipe(new ItemStack(MATEBlocks.basicAlloyFurnace), true,
                "BAB", "AFA", "BAB",
                'B', MATEBlocks.refractoryBricks,
                'A', Item.ingotAncientMetal,
                'F', Block.furnaceObsidianIdle);
        registerAlloyRecipes();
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
    }

    private static void registerSmelting(SmeltingRecipeRegisterEvent event) {
        event.register(Item.getItem(MATEBlocks.tinOre), new ItemStack(MATEItems.tinIngot), 2);
    }
}
