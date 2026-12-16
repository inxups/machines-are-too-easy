package com.pixulse.machines.register;

import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AssemblerRecipe;
import net.minecraft.Block;
import net.minecraft.Item;
import net.minecraft.ItemStack;

import java.util.List;

import static com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile.*;
import static com.pixulse.machines.register.IndustrialAlloy.*;

final class IndustrialAlloyRecipes {
    private IndustrialAlloyRecipes() {
    }

    static void register() {
        // Keep bootstrap sources for brass, cupronickel and conductive frames.
        reduce(Item.getItem(MATEBlocks.tinOre), 1, MATEItems.zincDust, HEAT_LEVEL_LAVA);
        reduce(Item.getItem(Block.oreIron), 1, MATEItems.nickelDust, HEAT_LEVEL_MANTLE);
        reduce(Item.netherQuartz, 2, MATEItems.silicon, HEAT_LEVEL_MANTLE);

        mix(Item.ingotCopper, 3, MATEItems.tinNugget, 6, BRONZE, 3, HEAT_LEVEL_LAVA, 0);
        mix(Item.ingotCopper, 3, Item.ingotSilver, 1, SILVER_COPPER, 4, HEAT_LEVEL_LAVA, 0);
        mix(MATEItems.tinIngot, 3, MATEItems.zincDust, 1, FUSIBLE_ALLOY, 4, HEAT_LEVEL_LAVA, 0);
        mix(MATEItems.tinIngot, 3, BRONZE.ingot, 1, BEARING_ALLOY, 4, HEAT_LEVEL_LAVA, 0);

        mix(MATEItems.steelIngot, 4, Item.coal, 1, CAST_IRON, 4, HEAT_LEVEL_MANTLE, 0);
        mix(Item.ingotCopper, 3, MATEItems.nickelDust, 1, CUPRONICKEL, 4, HEAT_LEVEL_MANTLE, 0);
        mix(MATEItems.steelIngot, 4, MATEItems.manganeseDust, 1, MANGANESE_STEEL, 4, HEAT_LEVEL_MANTLE, 0);
        mix(MATEItems.steelIngot, 4, MATEItems.silicon, 1, SILICON_STEEL, 4, HEAT_LEVEL_MANTLE, 0);
        mix(BRONZE.ingot, 3, Item.ingotAncientMetal, 1, ANCIENT_BRONZE, 4, HEAT_LEVEL_MANTLE, 0);

        mix(MATEItems.steelIngot, 4, MATEItems.chromiumDust, 1, CHROMIUM_STEEL, 4, HEAT_LEVEL_CORE, 25);
        mix(MATEItems.nickelDust, 3, MATEItems.chromiumDust, 1, NICHROME, 4, HEAT_LEVEL_CORE, 25);
        mix(CUPRONICKEL.ingot, 2, MATEItems.nickelDust, 1, CONSTANTAN, 3, HEAT_LEVEL_CORE, 25);
        mix(IndustrialPart.REFINED_STEEL_INGOT.item, 3, Item.ingotAncientMetal, 1, ANCIENT_STEEL, 4, HEAT_LEVEL_CORE, 25);

        mix(CHROMIUM_STEEL.ingot, 4, MATEItems.nickelDust, 1, STAINLESS_STEEL, 4, HEAT_LEVEL_NONE, 50);
        mix(CHROMIUM_STEEL.ingot, 4, MATEItems.silicon, 1, HEAT_RESISTANT_STEEL, 4, HEAT_LEVEL_NONE, 50);
        mix(MANGANESE_STEEL.ingot, 4, MATEItems.silicon, 1, SPRING_STEEL, 4, HEAT_LEVEL_NONE, 50);
        mix(Item.ingotCopper, 3, MATEItems.aluminumDust, 1, ALUMINUM_BRONZE, 4, HEAT_LEVEL_NONE, 25);
        mix(MATEItems.aluminumDust, 4, Item.copperNugget, 2, DURALUMIN, 4, HEAT_LEVEL_NONE, 50);
        mix(CHROMIUM_STEEL.ingot, 4, MATEItems.molybdenumDust, 1, CHROMOLY_STEEL, 4, HEAT_LEVEL_NONE, 75);
        electric(HIGH_SPEED_STEEL.key, List.of(new AlloyIngredient(IndustrialPart.REFINED_STEEL_INGOT.item, 4),
                new AlloyIngredient(MATEItems.chromiumDust, 1), new AlloyIngredient(MATEItems.tungstenDust, 1)),
                HIGH_SPEED_STEEL.ingot, 4, MATEFluid.MOLTEN_HIGH_SPEED_STEEL, 75);
        mix(Item.ingotCopper, 3, Item.ingotMithril, 1, MITHRIL_COPPER, 4, HEAT_LEVEL_NONE, 75);

        // These three charges require industrial melting and casting.
        mix(IndustrialPart.REFINED_STEEL_INGOT.item, 3, Item.ingotMithril, 1, MITHRIL_STEEL, 4, HEAT_LEVEL_NONE, null);
        mix(IndustrialPart.REFINED_STEEL_INGOT.item, 3, Item.ingotAdamantium, 1, ADAMANTIUM_STEEL, 4, HEAT_LEVEL_NONE, null);
        mix(Item.ingotAdamantium, 1, MATEItems.tungstenDust, 1, ADAMANTIUM_TUNGSTEN, 2, HEAT_LEVEL_NONE, null);

        var zinc = List.of(new AlloyIngredient(Item.ingotCopper, 3), new AlloyIngredient(MATEItems.zincDust, 1));
        AlloyRecipeRegistry.register(new AlloyRecipe(zinc, new ItemStack(MATEItems.brassIngot, 4), TIER, HEAT_LEVEL_LAVA, 1200));
        electric("brass_zinc", zinc, MATEItems.brassIngot, 4, MATEFluid.MOLTEN_BRASS, 0);
        electric("brass", List.of(new AlloyIngredient(Item.ingotCopper, 3), new AlloyIngredient(MATEItems.tinIngot, 1)),
                MATEItems.brassIngot, 3, MATEFluid.MOLTEN_BRASS, 0);
        electric("steel_coal", List.of(new AlloyIngredient(Item.ingotIron, 4), new AlloyIngredient(Item.coal, 0, 1)),
                MATEItems.steelIngot, 4, MATEFluid.MOLTEN_STEEL, 0);
        induction("stainless_direct", List.of(new AlloyIngredient(MATEItems.steelIngot, 4),
                new AlloyIngredient(MATEItems.chromiumDust, 1), new AlloyIngredient(MATEItems.nickelDust, 1)),
                STAINLESS_STEEL.ingot, 4, MATEFluid.MOLTEN_STAINLESS_STEEL, 50);
    }

    private static void reduce(Item source, int count, Item output, int heat) {
        AlloyRecipeRegistry.register(new AlloyRecipe(List.of(new AlloyIngredient(source, count),
                new AlloyIngredient(Item.coal, 0, 1)), new ItemStack(output, 1), TIER, heat, 800));
    }

    private static void mix(Item base, int amount, Item additive, int dose, IndustrialAlloy alloy, int count,
                            int naturalHeat, Integer inductionHeat) {
        var inputs = List.of(new AlloyIngredient(base, amount),
                new AlloyIngredient(additive, additive == Item.coal ? 0 : -1, dose));
        if (naturalHeat != HEAT_LEVEL_NONE) {
            int ticks = alloy == CAST_IRON ? 1200 : 400 + 800 * naturalHeat;
            AlloyRecipeRegistry.register(new AlloyRecipe(inputs, new ItemStack(alloy.ingot, count), TIER, naturalHeat, ticks));
        }
        electric(alloy.key, inputs, alloy.ingot, count, MATEFluid.byId("molten_" + alloy.key), inductionHeat);
    }

    private static void electric(String id, List<AlloyIngredient> inputs, Item output, int count,
                                 MATEFluid melt, Integer inductionHeat) {
        if (inductionHeat != null) induction(id, inputs, output, count, melt, inductionHeat);
        IndustrialMachine.ALLOY_SMELTER.recipes.add(new AssemblerRecipe(id, inputs, null, 0, null,
                List.of(), List.of(new AssemblerRecipe.Volume(melt, count * 144)), 240, 96, 0, null));
    }

    private static void induction(String id, List<AlloyIngredient> inputs, Item output, int count,
                                  MATEFluid melt, int heat) {
        IndustrialMachine.INDUCTION_FURNACE.recipes.add(new AssemblerRecipe(id, inputs, null, 0, null,
                List.of(new ItemStack(output, count)), List.of(), 480 + 4 * heat, heat == 0 ? 64 : 96, 0, null,
                new AssemblerRecipe.Induction(melt, heat), AssemblerRecipe.Conditions.NONE));
    }
}
