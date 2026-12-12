package com.pixulse.machines.client.emi;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.gui.AssemblerGui;
import com.pixulse.machines.client.gui.GraviticCollapserGui;
import com.pixulse.machines.gravitic.GraviticCollapserStructure;
import com.pixulse.machines.gravitic.GraviticPylonStructure;
import com.pixulse.machines.gravitic.GraviticRecipe;
import com.pixulse.machines.gravitic.GraviticRecipeRegistry;
import com.pixulse.machines.gravitic.GraviticTier;
import com.pixulse.machines.gravitic.GraviticTransmitterStructure;
import com.pixulse.machines.client.gui.RefineryGui;
import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.AssemblerStructure;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.CrusherStructure;
import com.pixulse.machines.machine.CrusherTile;
import com.pixulse.machines.machine.ExtractorStructure;
import com.pixulse.machines.machine.FoundryStructure;
import com.pixulse.machines.machine.FoundryTile;
import com.pixulse.machines.machine.RefineryStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.recipe.AlloyRecipe;
import com.pixulse.machines.recipe.AlloyRecipeRegistry;
import com.pixulse.machines.recipe.AnvilPlateRecipes;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import com.pixulse.machines.recipe.ExtractionRecipe;
import com.pixulse.machines.recipe.ProcessingRecipe;
import com.pixulse.machines.recipe.ProcessingRecipeRegistry;
import com.pixulse.machines.recipe.RefineryRecipe;
import com.pixulse.machines.recipe.RefineryRecipeRegistry;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.Block;
import net.minecraft.BlockAnvil;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.ResourceLocation;
import shims.java.net.minecraft.text.Text;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MATEEmiPlugin implements EmiPlugin {
    @Override
    public void initialize(EmiInitRegistry registry) {
        registry.addIngredientSerializer(FluidEmiStack.class, new FluidEmiStack.Serializer());
    }

    @Override
    public void register(EmiRegistry registry) {
        for (MATEFluid fluid : MATEFluid.values()) {
            registry.addEmiStack(FluidEmiStack.of(fluid, FluidBuckets.BUCKET_VOLUME));
        }

        registry.addStackProvider(AssemblerGui.class, (screen, mouseX, mouseY) -> {
            MATEFluid fluid = screen.hoveredTankFluid(mouseX, mouseY);
            int amount = screen.hoveredTankFluidAmount(mouseX, mouseY);
            if (fluid != null && amount > 0) {
                return new EmiStackInteraction(FluidEmiStack.of(fluid, amount), null, false);
            }
            return EmiStackInteraction.EMPTY;
        });

        registry.addStackProvider(RefineryGui.class, (screen, mouseX, mouseY) -> {
            MATEFluid fluid = screen.hoveredTankFluid(mouseX, mouseY);
            int amount = screen.hoveredTankFluidAmount(mouseX, mouseY);
            if (fluid != null && amount > 0) {
                return new EmiStackInteraction(FluidEmiStack.of(fluid, amount), null, false);
            }
            return EmiStackInteraction.EMPTY;
        });

        registry.addStackProvider(GraviticCollapserGui.class, (screen, mouseX, mouseY) -> {
            MATEFluid fluid = screen.hoveredTankFluid(mouseX, mouseY);
            int amount = screen.hoveredTankFluidAmount(mouseX, mouseY);
            if (fluid != null && amount > 0) {
                return new EmiStackInteraction(FluidEmiStack.of(fluid, amount), null, false);
            }
            return EmiStackInteraction.EMPTY;
        });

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

        EmiRecipeCategory crusher = registerCategory(registry, "crusher", MATEBlocks.crusher);
        registry.addRecipe(new CrushingEmiRecipe(crusher, CrusherTile.STEEL_DUST));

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

        EmiRecipeCategory assembler = registerCategory(registry, "assembler", MATEBlocks.assemblerController);
        for (AssemblerRecipe recipe : AssemblerRecipeRegistry.recipes()) {
            registry.addRecipe(new AssemblerEmiRecipe(assembler, "assembler", recipe));
        }

        EmiRecipeCategory foundry = registerCategory(registry, "foundry", MATEBlocks.foundryController);
        registry.addRecipe(new AssemblerEmiRecipe(foundry, "foundry", FoundryTile.KINETIC_MITHRIL));

        EmiRecipeCategory extractor = registerCategory(registry, "extractor", MATEBlocks.extractorController);
        registry.addRecipe(new ExtractionEmiRecipe(extractor, ExtractionRecipe.RUBBER));

        EmiRecipeCategory refinery = registerCategory(registry, "refinery", MATEBlocks.refineryController);
        for (RefineryRecipe recipe : RefineryRecipeRegistry.recipes()) {
            registry.addRecipe(new RefineryEmiRecipe(refinery, recipe));
        }

        EmiRecipeCategory gravitic = registerCategory(registry, "gravitic_collapser", MATEBlocks.graviticCollapserController);
        registry.addWorkstation(gravitic, EmiStack.of(MATEBlocks.graviticPylonController));
        registry.addWorkstation(gravitic, EmiStack.of(MATEBlocks.graviticTransmitter));
        for (GraviticRecipe recipe : GraviticRecipeRegistry.recipes()) {
            registry.addRecipe(new GraviticEmiRecipe(gravitic, recipe));
        }

        registerMultiblocks(registry);

        EmiRecipeCategory fluidContainer = new EmiRecipeCategory(
                id("fluid_container"), FluidEmiStack.of(MATEFluid.WATER, FluidBuckets.BUCKET_VOLUME));
        registry.addCategory(fluidContainer);
        registry.addWorkstation(fluidContainer, EmiStack.of(MATEBlocks.assemblerController));
        for (MATEFluid fluid : MATEFluid.values()) {
            List<EmiStack> buckets = findFluidBuckets(fluid);
            if (!buckets.isEmpty()) {
                registry.addRecipe(new FluidBucketEmiRecipe(fluidContainer, fluid, EmiIngredient.of(buckets)));
            }
        }
    }

    private static void registerMultiblocks(EmiRegistry registry) {
        EmiRecipeCategory category = new EmiRecipeCategory(id("multiblock"), EmiStack.of(MATEBlocks.basicMachineStructure));
        registry.addCategory(category);
        registry.addRecipe(new MultiblockEmiRecipe(category, SolidFuelGeneratorStructure.ID,
                MATEBlocks.generatorController, SolidFuelGeneratorStructure.LAYERS,
                Map.of('B', MATEBlocks.refractoryBricks, 'O', MATEBlocks.powerOutlet), Map.of()));
        registry.addRecipe(new MultiblockEmiRecipe(category, SolidFuelGeneratorStructure.OIL_ID,
                MATEBlocks.oilGeneratorController, SolidFuelGeneratorStructure.OIL_LAYERS,
                Map.of('B', MATEBlocks.refractoryBricks, 'O', MATEBlocks.powerOutlet,
                        'T', MATEBlocks.kineticMithrilFluidTank),
                Map.of('T', Text.translatable("mate.generator.oil_rate"))));
        registry.addRecipe(new MultiblockEmiRecipe(category, AssemblerStructure.ID,
                MATEBlocks.assemblerController, AssemblerStructure.LAYERS, Map.of(), Map.of()));
        registry.addRecipe(new MultiblockEmiRecipe(category, CrusherStructure.ID,
                MATEBlocks.crusher, CrusherStructure.LAYERS, Map.of(), Map.of()));
        registry.addRecipe(new MultiblockEmiRecipe(category, ExtractorStructure.ID,
                MATEBlocks.extractorController, ExtractorStructure.LAYERS,
                Map.of('T', MATEBlocks.kineticMithrilFluidTank, 'W', MATEBlocks.workBlock), Map.of()));
        registry.addRecipe(new MultiblockEmiRecipe(category, RefineryStructure.ID,
                MATEBlocks.refineryController, RefineryStructure.LAYERS,
                Map.of('T', MATEBlocks.kineticMithrilFluidTank, 'O', MATEBlocks.kineticMithrilFluidTank),
                Map.of('T', Text.translatable("mate.emi.multiblock.input_tank"),
                        'O', Text.translatable("mate.emi.multiblock.output_tank"))));
        registry.addRecipe(new MultiblockEmiRecipe(category, FoundryStructure.ID,
                MATEBlocks.foundryController, FoundryStructure.LAYERS,
                Map.of('B', MATEBlocks.refractoryBricks), Map.of()));
        for (int radius = 1; radius <= 3; radius++) {
            registry.addRecipe(new MultiblockEmiRecipe(category, id("water_wheel_" + radius),
                    MATEBlocks.waterWheel, MultiblockEmiRecipe.wheelLayers(radius),
                    Map.of('P', MATEBlocks.wheelPaddle, 'S', MATEBlocks.wheelSpoke),
                    Map.of('C', Text.translatable("mate.emi.multiblock.assemble"))));
        }
        registry.addRecipe(new WindmillEmiRecipe(category, id("/multiblock/windmill_rotor")));
        registry.addRecipe(new MultiblockEmiRecipe(category, GraviticCollapserStructure.ID,
                MATEBlocks.graviticCollapserController, GraviticCollapserStructure.EMI_LAYERS,
                Map.of('H', MATEBlocks.graviticCasing,
                        'M', MATEBlocks.graviticCoil,
                        'P', MATEBlocks.graviticFocalPole,
                        'E', MATEBlocks.graviticEnergyHatch,
                        'I', MATEBlocks.graviticItemHatch,
                        'L', MATEBlocks.graviticFluidHatch),
                Map.of('E', Text.translatable("mate.emi.gravitic.hatch_hint"),
                        'I', Text.translatable("mate.emi.gravitic.hatch_hint"),
                        'L', Text.translatable("mate.emi.gravitic.hatch_hint"))));
        registry.addRecipe(new MultiblockEmiRecipe(category, GraviticPylonStructure.ID,
                MATEBlocks.graviticPylonController, GraviticPylonStructure.LAYERS,
                Map.of('S', MATEBlocks.graviticPylonController,
                        'H', MATEBlocks.graviticCasing,
                        'M', MATEBlocks.graviticCoil,
                        'P', MATEBlocks.graviticFocalPole),
                Map.of('S', Text.translatable("mate.emi.gravitic.pylon_hint"))));
        registry.addRecipe(new MultiblockEmiRecipe(category, GraviticTransmitterStructure.ID,
                MATEBlocks.graviticTransmitter, GraviticTransmitterStructure.LAYERS,
                Map.of('T', MATEBlocks.graviticTransmitter,
                        'H', MATEBlocks.graviticCasing,
                        'M', MATEBlocks.graviticCoil,
                        'P', MATEBlocks.graviticFocalPole),
                Map.of('T', Text.translatable("mate.emi.gravitic.transmitter_hint"))));
    }

    private static List<EmiStack> findFluidBuckets(MATEFluid fluid) {
        List<EmiStack> buckets = new ArrayList<>();
        for (Item item : Item.itemsList) {
            if (item == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            if (FluidBuckets.getFluid(stack) == fluid) {
                buckets.add(EmiStack.of(stack));
            }
        }
        return buckets;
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

    private static String formatChancePercent(float chance) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(chance * 100.0F);
    }

    private static final class CrushingEmiRecipe extends BasicEmiRecipe {
        private final int durationTicks;

        private CrushingEmiRecipe(EmiRecipeCategory category, ProcessingRecipe recipe) {
            super(category, id("/crusher/" + recipe.id()), 156, 38);
            this.inputs = List.of(ingredient(recipe.inputItem(), recipe.inputSubtype(), recipe.inputCount()));
            this.outputs = List.of(EmiStack.of(recipe.outputCopy()));
            this.durationTicks = recipe.durationTicks();
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(inputs.get(0), 32, 4);
            widgets.addFillingArrow(63, 4, durationTicks * 50);
            widgets.addSlot(outputs.get(0), 101, 0).large(true).recipeContext(this);
            widgets.addText(Text.translatable("mate.emi.assembler_energy", durationTicks, CrusherTile.ENERGY_PER_TICK,
                    durationTicks * CrusherTile.ENERGY_PER_TICK), 2, 26, -1, true);
        }
    }

    private static final class AnvilPressingRecipe extends BasicEmiRecipe {
        private final float chance;

        private AnvilPressingRecipe(EmiRecipeCategory category, AnvilPlateRecipes.Recipe recipe) {
            super(category, id("/falling_anvil/" + recipe.id()), 118, recipe.chance() < 1.0F ? 44 : 34);
            this.chance = recipe.chance();
            this.inputs = List.of(EmiStack.of(recipe.ingot()));
            this.outputs = List.of(EmiStack.of(recipe.plate()).setChance(recipe.chance()));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(inputs.get(0), 18, 4);
            widgets.addTexture(EmiTexture.FULL_ARROW, 46, 4);
            widgets.addSlot(outputs.get(0), 80, 0).large(true).recipeContext(this);
            widgets.addText(Text.translatable("mate.emi.falling_anvil"), 2, 26, -1, true);
            if (chance < 1.0F) {
                widgets.addText(Text.translatable("mate.emi.chance", formatChancePercent(chance)), 2, 36, -1, true);
            }
        }
    }

    private static final class MachineRecipe extends BasicEmiRecipe {
        private final int durationTicks;
        private final int minHeatLevel;

        private MachineRecipe(EmiRecipeCategory category, String path, List<EmiIngredient> inputs, ItemStack output,
                              int durationTicks, int minHeatLevel) {
            super(category, id(path), minHeatLevel > 0 ? 142 : 104, minHeatLevel > 0 ? 44 : 34);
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
                Text heatText = minHeatLevel >= BasicAlloyFurnaceTile.HEAT_LEVEL_LAVA
                        && minHeatLevel <= BasicAlloyFurnaceTile.MAX_HEAT_LEVEL
                        ? Text.translatable("mate.emi.min_heat." + minHeatLevel)
                        : Text.translatable("mate.emi.min_heat", minHeatLevel);
                widgets.addText(heatText, 2, 36, -1, true);
            }
        }
    }

    private static final class GraviticEmiRecipe extends BasicEmiRecipe {
        private final List<EmiIngredient> itemInputs;
        private final EmiStack fluidStack;
        private final int fluidAmount;
        private final List<EmiStack> itemOutputs;
        private final int minTier;
        private final int totalEnergy;

        private GraviticEmiRecipe(EmiRecipeCategory category, GraviticRecipe recipe) {
            super(category, id("/gravitic/" + recipe.id()), 150, 66);
            List<EmiIngredient> items = new ArrayList<>();
            for (AlloyIngredient input : recipe.inputs()) {
                items.add(ingredient(input.item(), input.subtype(), input.count()));
            }
            itemInputs = List.copyOf(items);
            fluidAmount = recipe.fluidAmount();
            fluidStack = recipe.fluidInput() == null ? null : FluidEmiStack.of(recipe.fluidInput(), fluidAmount);
            itemOutputs = recipe.outputCopies().stream().map(EmiStack::of).toList();
            minTier = recipe.minTier();
            totalEnergy = recipe.totalEnergy();

            List<EmiIngredient> allInputs = new ArrayList<>(itemInputs);
            if (fluidStack != null) {
                allInputs.add(fluidStack);
            }
            inputs = List.copyOf(allInputs);
            outputs = List.copyOf(itemOutputs);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            EmiIngredient tankContent = fluidStack == null ? EmiStack.EMPTY : fluidStack;
            widgets.add(new FluidTankSlotWidget(
                    tankContent, 2, 2, 16, 42, Math.max(FluidBuckets.BUCKET_VOLUME, fluidAmount)));

            for (int slot = 0; slot < 4; slot++) {
                int sx = 24 + (slot % 2) * 18;
                int sy = 4 + (slot / 2) * 18;
                widgets.addSlot(slot < itemInputs.size() ? itemInputs.get(slot) : EmiStack.EMPTY, sx, sy);
            }

            widgets.addFillingArrow(66, 15, 2500);

            for (int outIdx = 0; outIdx < 2; outIdx++) {
                int sy = itemOutputs.size() == 1 ? 10 : 4 + outIdx * 18;
                if (outIdx < itemOutputs.size()) {
                    SlotWidget w = widgets.addSlot(itemOutputs.get(outIdx), 96, sy).recipeContext(this);
                    if (itemOutputs.size() == 1) {
                        w.large(true);
                    }
                }
            }

            widgets.addText(Text.translatable(GraviticTier.translationKey(minTier)),
                    2, 47, GraviticTier.glowColorArgb(minTier), true);
            widgets.addText(Text.translatable("mate.emi.gravitic.energy", totalEnergy),
                    2, 57, -1, true);
        }
    }

    private static final class AssemblerEmiRecipe extends BasicEmiRecipe {
        private final List<EmiIngredient> itemInputs;
        private final EmiStack fluidStack;
        private final int fluidAmount;
        private final int durationTicks;
        private final int energyPerTick;
        private final int totalEnergy;

        private AssemblerEmiRecipe(EmiRecipeCategory category, String machine, AssemblerRecipe recipe) {
            super(category, id("/" + machine + "/" + recipe.id()), 140, 70);
            List<EmiIngredient> items = new ArrayList<>();
            for (AlloyIngredient input : recipe.itemInputs()) {
                items.add(ingredient(input.item(), input.subtype(), input.count()));
            }
            this.itemInputs = List.copyOf(items);
            this.fluidAmount = recipe.fluidAmount();
            this.fluidStack = recipe.fluidInput() != null && fluidAmount > 0
                    ? FluidEmiStack.of(recipe.fluidInput(), fluidAmount)
                    : EmiStack.EMPTY;

            List<EmiIngredient> allInputs = new ArrayList<>(items);
            if (!fluidStack.isEmpty()) {
                allInputs.add(fluidStack);
            }
            this.inputs = List.copyOf(allInputs);
            this.outputs = List.of(EmiStack.of(recipe.outputCopy()));
            this.durationTicks = recipe.durationTicks();
            this.energyPerTick = recipe.energyPerTick();
            this.totalEnergy = recipe.totalEnergy();
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.add(new FluidTankSlotWidget(
                    fluidStack, 2, 2, 16, 54, Math.max(FluidBuckets.BUCKET_VOLUME, fluidAmount)));

            for (int slot = 0; slot < 9; slot++) {
                int sx = 22 + (slot % 3) * 18;
                int sy = 2 + (slot / 3) * 18;
                EmiIngredient stack = slot < itemInputs.size() ? itemInputs.get(slot) : EmiStack.EMPTY;
                widgets.addSlot(stack, sx, sy);
            }

            int animationTime = (int) Math.min(durationTicks * 50L, Integer.MAX_VALUE);
            widgets.addFillingArrow(80, 20, animationTime);
            widgets.addSlot(outputs.get(0), 110, 16).large(true).recipeContext(this);
            widgets.addText(Text.translatable("mate.emi.assembler_energy",
                    durationTicks, energyPerTick, totalEnergy), 2, 59, -1, true);
        }
    }

    private static final class ExtractionEmiRecipe extends BasicEmiRecipe {
        private final ExtractionRecipe recipe;

        private ExtractionEmiRecipe(EmiRecipeCategory category, ExtractionRecipe recipe) {
            super(category, id("/extractor/" + recipe.output().id()), 156, 64);
            this.recipe = recipe;
            this.inputs = List.of(ingredient(Item.getItem(recipe.input()), -1, 1));
            this.outputs = List.of(FluidEmiStack.of(recipe.output(), recipe.amount()));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(inputs.get(0), 26, 10);
            widgets.addFillingArrow(55, 10, recipe.durationTicks() * 50);
            widgets.add(new FluidTankSlotWidget(outputs.get(0), 98, 2, 16, 32, recipe.amount())
                    .recipeContext(this));
            widgets.addText(Text.translatable("mate.emi.fluid_amount", recipe.amount()), 118, 13, -1, true);
            widgets.addText(Text.translatable("mate.emi.extractor_target"), 2, 39, -1, true);
            widgets.addText(Text.translatable("mate.emi.assembler_energy",
                    recipe.durationTicks(), recipe.energyPerTick(), recipe.totalEnergy()), 2, 52, -1, true);
        }
    }

    private static final class RefineryEmiRecipe extends BasicEmiRecipe {
        private final RefineryRecipe recipe;

        private RefineryEmiRecipe(EmiRecipeCategory category, RefineryRecipe recipe) {
            super(category, id("/refinery/" + recipe.id()), 156, 56);
            this.recipe = recipe;
            this.inputs = List.of(FluidEmiStack.of(recipe.inputFluid(), recipe.inputAmount()));
            List<EmiStack> outs = new ArrayList<>();
            if (recipe.hasItemOutput()) {
                outs.add(EmiStack.of(recipe.outputItemCopy()));
            }
            if (recipe.hasFluidOutput()) {
                outs.add(FluidEmiStack.of(recipe.outputFluid(), recipe.outputFluidAmount()));
            }
            this.outputs = List.copyOf(outs);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.add(new FluidTankSlotWidget(inputs.get(0), 16, 2, 16, 32, recipe.inputAmount()));
            widgets.addFillingArrow(46, 10, recipe.durationTicks() * 50);
            if (recipe.hasItemOutput() && recipe.hasFluidOutput()) {
                widgets.addSlot(outputs.get(0), 82, 10).recipeContext(this);
                widgets.add(new FluidTankSlotWidget(outputs.get(1), 110, 2, 16, 32, recipe.outputFluidAmount())
                        .recipeContext(this));
                widgets.addText(Text.translatable("mate.emi.fluid_amount", recipe.outputFluidAmount()), 104, 36, -1, true);
            } else if (recipe.hasItemOutput()) {
                widgets.addSlot(outputs.get(0), 86, 10).recipeContext(this);
            } else if (recipe.hasFluidOutput()) {
                widgets.add(new FluidTankSlotWidget(outputs.get(0), 86, 2, 16, 32, recipe.outputFluidAmount())
                        .recipeContext(this));
                widgets.addText(Text.translatable("mate.emi.fluid_amount", recipe.outputFluidAmount()), 80, 36, -1, true);
            }
            widgets.addText(Text.translatable("mate.emi.fluid_amount", recipe.inputAmount()), 6, 36, -1, true);
            widgets.addText(Text.translatable("mate.emi.assembler_energy", recipe.durationTicks(),
                    recipe.energyPerTick(), recipe.totalEnergy()), 2, 46, -1, true);
        }
    }

    private static final class FluidBucketEmiRecipe extends BasicEmiRecipe {
        private FluidBucketEmiRecipe(EmiRecipeCategory category, MATEFluid fluid, EmiIngredient buckets) {
            super(category, id("/fluid_container/" + fluid.id()), 128, 40);
            this.inputs = List.of(buckets);
            this.outputs = List.of(FluidEmiStack.of(fluid, FluidBuckets.BUCKET_VOLUME));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(inputs.get(0), 14, 9);
            widgets.addTexture(EmiTexture.FULL_ARROW, 38, 9);
            widgets.add(new FluidTankSlotWidget(outputs.get(0), 68, 2, 16, 36, FluidBuckets.BUCKET_VOLUME)
                    .recipeContext(this));
        }
    }
}
