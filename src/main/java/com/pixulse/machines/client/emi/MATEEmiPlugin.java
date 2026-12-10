package com.pixulse.machines.client.emi;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import com.pixulse.machines.recipe.AnvilPlateRecipes;
import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.Block;
import net.minecraft.BlockAnvil;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.ResourceLocation;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class MATEEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        EmiRecipeCategory alloy = registerCategory(registry, "basic_alloy_furnace", MATEBlocks.basicAlloyFurnace);
        List<AlloyRecipe> alloyRecipes = AlloyRecipeRegistry.recipes();
        for (int i = 0; i < alloyRecipes.size(); i++) {
            AlloyRecipe recipe = alloyRecipes.get(i);
            if (recipe.tier() > BasicAlloyFurnaceTile.TIER || recipe.inputs().size() > 2
                    || recipe.minHeatLevel() > BasicAlloyFurnaceTile.MAX_HEAT_LEVEL) {
                continue;
            }
            List<EmiIngredient> inputs = recipe.inputs().stream()
                    .map(input -> ingredient(input.item(), input.subtype(), input.count()))
                    .toList();
            registry.addRecipe(new MachineRecipe(alloy, "/alloy/" + i, inputs, recipe.outputCopy(),
                    recipe.durationTicks(), recipe.minHeatLevel()));
        }

        EmiRecipeCategory processing = registerCategory(registry, "processing_station", MATEBlocks.processingStation);
        for (ProcessingRecipe recipe : ProcessingRecipeRegistry.recipes()) {
            EmiIngredient input = ingredient(recipe.inputItem(), recipe.inputSubtype(), recipe.inputCount());
            registry.addRecipe(new MachineRecipe(processing, "/processing/" + recipe.id(), List.of(input),
                    recipe.outputCopy(), recipe.durationTicks(), 0));
        }

        EmiStack anvil = EmiStack.of(Block.anvil);
        EmiRecipeCategory pressing = new EmiRecipeCategory(id("falling_anvil"), anvil);
        registry.addCategory(pressing);
        for (Block block : Block.blocksList) {
            if (block instanceof BlockAnvil) {
                registry.addWorkstation(pressing, EmiStack.of(block));
            }
        }
        for (AnvilPlateRecipes.Recipe recipe : AnvilPlateRecipes.recipes()) {
            registry.addRecipe(new AnvilPressingRecipe(pressing, recipe));
        }
    }

    private static EmiRecipeCategory registerCategory(EmiRegistry registry, String name, Block block) {
        EmiStack workstation = EmiStack.of(block);
        EmiRecipeCategory category = new EmiRecipeCategory(id(name), workstation);
        registry.addCategory(category);
        registry.addWorkstation(category, workstation);
        return category;
    }

    private static EmiIngredient ingredient(Item item, int subtype, int count) {
        if (subtype >= 0 || !item.getHasSubtypes()) {
            return EmiStack.of(new ItemStack(item, count, Math.max(0, subtype)));
        }

        List<ItemStack> stacks = new ArrayList<>();
        item.getSubItems(item.itemID, item.getCreativeTab(), stacks);
        if (stacks.isEmpty()) {
            return EmiStack.of(item, count);
        }
        return EmiIngredient.of(stacks.stream().map(stack -> EmiStack.of(stack, 1)).toList()).setAmount(count);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(MachinesAreTooEasy.NAMESPACE, path);
    }

    private static final class AnvilPressingRecipe extends BasicEmiRecipe {
        private AnvilPressingRecipe(EmiRecipeCategory category, AnvilPlateRecipes.Recipe recipe) {
            super(category, id("/falling_anvil/" + recipe.id()), 118, 34);
            this.inputs = List.of(EmiStack.of(recipe.ingot()));
            this.outputs = List.of(EmiStack.of(recipe.plate()));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(inputs.get(0), 18, 4);
            widgets.addTexture(EmiTexture.FULL_ARROW, 46, 4);
            widgets.addSlot(outputs.get(0), 80, 0).large(true).recipeContext(this);
            widgets.addText(Text.translatable("mate.emi.falling_anvil"), 2, 26, -1, true);
        }
    }

    private static final class MachineRecipe extends BasicEmiRecipe {
        private final int durationTicks;
        private final int minHeatLevel;

        private MachineRecipe(EmiRecipeCategory category, String path, List<EmiIngredient> inputs, ItemStack output,
                              int durationTicks, int minHeatLevel) {
            super(category, id(path), 104, minHeatLevel > 0 ? 44 : 34);
            this.inputs = inputs;
            this.outputs = List.of(EmiStack.of(output));
            this.durationTicks = durationTicks;
            this.minHeatLevel = minHeatLevel;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            int inputX = inputs.size() == 1 ? 22 : 2;
            for (int i = 0; i < inputs.size(); i++) {
                widgets.addSlot(inputs.get(i), inputX + 20 * i, 4);
            }
            int animationTime = (int) Math.min(durationTicks * 50L, Integer.MAX_VALUE);
            widgets.addFillingArrow(46, 4, animationTime);
            widgets.addSlot(outputs.get(0), 76, 0).large(true).recipeContext(this);
            widgets.addText(Text.translatable("mate.emi.duration", durationTicks), 2, 26, -1, true);
            if (minHeatLevel > 0) {
                widgets.addText(Text.translatable("mate.emi.min_heat", minHeatLevel), 2, 36, -1, true);
            }
        }
    }
}
