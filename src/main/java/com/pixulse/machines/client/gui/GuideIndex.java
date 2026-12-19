package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.guide.GuideLayout;
import com.inxups.inxvscore.client.guide.ItemGuide;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.foundry.FoundryTile;
import com.pixulse.machines.machine.gravitic.GraviticRecipeRegistry;
import com.pixulse.machines.recipe.*;
import com.pixulse.machines.register.IndustrialMachine;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.*;

import java.util.*;
import java.util.function.Supplier;

/** Built lazily after recipe registration. Keep names untranslated until the page opens. */
final class GuideIndex {
    static final GuideIndex INSTANCE = new GuideIndex();
    private final Map<Item, Entry> entries = new IdentityHashMap<>();

    static final class Entry {
        final Set<Item> structures = new LinkedHashSet<>();
        final List<MachinePattern.Layout> layouts = new ArrayList<>();
        IndustrialMachine machine;
        final List<IRecipe> crafting = new ArrayList<>();
        final List<Smelting> smelting = new ArrayList<>();
        final List<Production> production = new ArrayList<>();
    }

    record Smelting(ItemStack output, Item input) {}

    record Production(ItemStack output, Item station, Supplier<GuideLayout> layout) {}

    Entry entry(Item item) { return entries.computeIfAbsent(item, unused -> new Entry()); }

    private GuideIndex() {
        for (var layout : MachinePattern.registered()) {
            var controller = Item.getItem(layout.controller());
            if (layout.layers().size() > 1 || layout.layers().get(0).size() > 1
                    || layout.layers().get(0).get(0).length() > 1) {
                entry(controller).layouts.add(layout);
            }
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
            if (r.hasItemOutput()) process(MATEBlocks.refineryController, List.of(r.outputItem()),
                    () -> MachineGuideRecipe.of(r));
        }
        for (var recipe : GraviticRecipeRegistry.recipes())
            process(MATEBlocks.graviticCollapserController, recipe.outputs(), () -> MachineGuideRecipe.of(recipe));
        for (var recipe : AlloyRecipeRegistry.recipes()) {
            if (recipe.tier() <= BasicAlloyFurnaceTile.TIER && recipe.inputs().size() <= 2
                    && recipe.minHeatLevel() <= BasicAlloyFurnaceTile.MAX_HEAT_LEVEL)
                process(MATEBlocks.basicAlloyFurnace, List.of(recipe.output()),
                        () -> MachineGuideRecipe.of(recipe));
        }
        for (var r : ProcessingRecipeRegistry.recipes()) process(MATEBlocks.processingStation, r);
        for (var r : CrusherTile.RECIPES) process(MATEBlocks.crusher, r);
        for (var r : AnvilPlateRecipes.recipes()) {
            process(Block.anvil, List.of(new ItemStack(r.plate())), () -> MachineGuideRecipe.of(r));
        }
        for (Object value : FurnaceRecipes.smelting().getSmeltingList().entrySet()) {
            var pair = (Map.Entry<?, ?>) value;
            if (!(pair.getKey() instanceof Integer id) || !(pair.getValue() instanceof ItemStack output)
                    || !MachinesAreTooEasy.NAMESPACE.equals(ItemGuide.namespace(output.getItem()))) continue;
            var input = Item.getItem(id);
            if (input == null) continue;
            entry(output.getItem()).smelting.add(new Smelting(output, input));
        }
        for (Object value : CraftingManager.getInstance().getRecipeList()) {
            if (!(value instanceof ShapedRecipes || value instanceof ShapelessRecipes)) continue;
            IRecipe recipe = (IRecipe) value;
            ItemStack output = recipe.getRecipeOutput();
            if (output == null || !MachinesAreTooEasy.NAMESPACE.equals(ItemGuide.namespace(output.getItem()))) continue;
            entry(output.getItem()).crafting.add(recipe);
        }
    }

    private void recipes(Block block, List<AssemblerRecipe> recipes) {
        for (var r : recipes) {
            process(block, r.products(), () -> MachineGuideRecipe.of(block, r));
        }
    }

    private void process(Block block, ProcessingRecipe r) {
        process(block, List.of(r.output()), () -> MachineGuideRecipe.of(block, r));
    }

    private void process(Block block, List<ItemStack> outputs, Supplier<GuideLayout> layout) {
        for (var output : outputs) {
            entry(output.getItem()).production.add(new Production(output, Item.getItem(block), layout));
        }
    }
}
