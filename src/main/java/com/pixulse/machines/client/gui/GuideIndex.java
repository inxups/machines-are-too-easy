package com.pixulse.machines.client.gui;

import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.foundry.FoundryTile;
import com.pixulse.machines.machine.gravitic.GraviticRecipeRegistry;
import com.pixulse.machines.recipe.*;
import com.pixulse.machines.register.IndustrialMachine;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.*;

import java.util.*;

/** Built lazily after recipe registration. Keep names untranslated until the page opens. */
final class GuideIndex {
    static final GuideIndex INSTANCE = new GuideIndex();
    private final Map<Item, Entry> entries = new IdentityHashMap<>();

    static final class Entry {
        final Set<Item> sources = new LinkedHashSet<>();
        final Set<Item> products = new LinkedHashSet<>();
        final Set<Item> structures = new LinkedHashSet<>();
        final Set<Item> makes = new LinkedHashSet<>();
        final Set<MATEFluid> fluids = new LinkedHashSet<>();
        final Set<MATEFluid> yields = new LinkedHashSet<>();
        MachinePattern.Layout layout;
        IndustrialMachine machine;
        boolean crafting;
    }

    Entry entry(Item item) { return entries.computeIfAbsent(item, unused -> new Entry()); }

    private GuideIndex() {
        for (var layout : MachinePattern.registered()) {
            var controller = Item.getItem(layout.controller());
            entry(controller).layout = layout;
            for (var block : layout.parts().values()) {
                var part = Item.getItem(block);
                if (part != null && part != controller) entry(part).structures.add(controller);
            }
        }
        for (var machine : IndustrialMachine.values()) {
            entry(Item.getItem(machine.controller)).machine = machine;
            recipes(machine.controller, machine.recipes);
        }
        recipes(MATEBlocks.assemblerController, AssemblerRecipeRegistry.recipes());
        recipes(MATEBlocks.foundryController, FoundryTile.RECIPES);
        for (var r : RefineryRecipeRegistry.recipes()) {
            if (r.outputItem() != null) process(MATEBlocks.refineryController, List.of(), List.of(r.outputItem()));
            if (r.outputFluid() != null) entry(Item.getItem(MATEBlocks.refineryController)).yields.add(r.outputFluid());
        }
        for (var recipe : GraviticRecipeRegistry.recipes())
            process(MATEBlocks.graviticCollapserController, recipe.inputs(), recipe.outputs());
        for (var recipe : AlloyRecipeRegistry.recipes()) {
            if (recipe.tier() <= BasicAlloyFurnaceTile.TIER && recipe.inputs().size() <= 2
                    && recipe.minHeatLevel() <= BasicAlloyFurnaceTile.MAX_HEAT_LEVEL)
                process(MATEBlocks.basicAlloyFurnace, recipe.inputs(), List.of(recipe.output()));
        }
        for (var r : ProcessingRecipeRegistry.recipes()) process(MATEBlocks.processingStation, r);
        for (var r : CrusherTile.RECIPES) process(MATEBlocks.crusher, r);
        for (var r : AnvilPlateRecipes.recipes()) {
            entry(r.plate()).sources.add(Item.getItem(Block.anvil));
            entry(r.ingot()).products.add(r.plate());
        }
        for (Object value : CraftingManager.getInstance().getRecipeList()) {
            if (!(value instanceof ShapedRecipes || value instanceof ShapelessRecipes)) continue;
            IRecipe recipe = (IRecipe) value;
            ItemStack output = recipe.getRecipeOutput();
            if (output == null || !ItemGuide.owns(output.getItem())) continue;
            entry(output.getItem()).crafting = true;
            var inputs = recipe.getComponents();
            if (inputs != null) for (ItemStack stack : inputs)
                if (stack != null) entry(stack.getItem()).products.add(output.getItem());
        }
    }

    private void recipes(Block block, List<AssemblerRecipe> recipes) {
        for (var r : recipes) {
            process(block, r.itemInputs(), r.products());
            for (var volume : r.fluids()) {
                entry(Item.getItem(block)).yields.add(volume.fluid());
                for (var input : r.itemInputs()) entry(input.item()).fluids.add(volume.fluid());
            }
        }
    }

    private void process(Block block, ProcessingRecipe r) {
        process(block, List.of(new AlloyIngredient(r.inputItem(), r.inputCount())), List.of(r.output()));
    }

    private void process(Block block, List<AlloyIngredient> inputs, List<ItemStack> outputs) {
        Item controller = Item.getItem(block);
        for (var stack : outputs) {
            Item product = stack.getItem();
            entry(product).sources.add(controller);
            entry(controller).makes.add(product);
            for (var input : inputs) entry(input.item()).products.add(product);
        }
    }
}
