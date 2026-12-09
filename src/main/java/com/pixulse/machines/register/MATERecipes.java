package com.pixulse.machines.register;

import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.events.CraftingRecipeRegisterEvent;
import net.minecraft.Item;
import net.minecraft.ItemStack;

final class MATERecipes {
    static void register() {
        Handlers.Crafting.register(MATERecipes::registerRecipes);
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
    }
}
