package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.guide.GuideItemSlot;
import com.inxups.inxvscore.client.guide.GuideLayout;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.gravitic.GraviticRecipe;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.recipe.*;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.Block;
import net.minecraft.I18n;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Adapt registered processes when a page opens, so labels follow the active language. */
final class MachineGuideRecipe {
    private final GuideLayout.Builder diagram = GuideLayout.builder();
    private final List<GuideItemSlot> inputs = new ArrayList<>();
    private final List<GuideItemSlot> outputs = new ArrayList<>();

    private MachineGuideRecipe(Block machine, List<AlloyIngredient> items, List<ItemStack> products) {
        diagram.title(new ItemStack(machine).getDisplayName());
        for (var part : items) {
            int subtype = part.subtype() >= 0 ? part.subtype() : part.item().getHasSubtypes() ? Short.MAX_VALUE : 0;
            inputs.add(new GuideItemSlot(new ItemStack(part.item(), part.count(), subtype)));
        }
        for (var product : products) outputs.add(new GuideItemSlot(product));
    }

    private static GuideItemSlot fluid(MATEFluid fluid, int amount) {
        return new GuideItemSlot((mc, x, y) -> FluidSprites.drawTiled(mc, fluid, x, y, 16, 16),
                List.of(I18n.getString(fluid.translationKey()), amount + " mB"));
    }

    private void cost(int ticks, int rate) {
        diagram.note(rate == 0 ? I18n.getStringParams("mate.emi.duration", ticks)
                : I18n.getStringParams("mate.emi.assembler_energy", ticks, rate, ticks * rate));
    }

    private GuideLayout layout() {
        int inRows = (inputs.size() + 2) / 3;
        int outRows = (outputs.size() + 2) / 3;
        int center = Math.max((inRows - 1) * 10, (outRows - 1) * 12);
        int arrow = Math.max(1, Math.min(3, inputs.size())) * 20 + 7;
        for (int i = 0; i < inputs.size(); i++) {
            diagram.input(i % 3 * 20, center - (inRows - 1) * 10 + i / 3 * 20, inputs.get(i));
        }
        diagram.arrow(arrow, center);
        for (int i = 0; i < outputs.size(); i++) {
            diagram.output(arrow + 32 + i % 3 * 24, center - (outRows - 1) * 12 + i / 3 * 24, outputs.get(i));
        }
        return diagram.layout();
    }

    static GuideLayout of(Block machine, AssemblerRecipe r) {
        var view = new MachineGuideRecipe(machine, r.itemInputs(), r.products());
        if (r.fluidInput() != null) view.inputs.add(fluid(r.fluidInput(), r.fluidAmount()));
        if (r.secondary() != null) view.inputs.add(fluid(r.secondary().fluid(), r.secondary().amount()));
        for (var v : r.fluids()) view.outputs.add(fluid(v.fluid(), v.amount()));
        var b = view.diagram;
        if (r.sourceBelow() != null) b.note(I18n.getString("mate.emi.below"));
        if (r.id().startsWith("flare_")) b.note(I18n.getString("mate.factory.vent"));
        if (r.induction() != null) {
            b.note(I18n.getStringParams("mate.emi.induction", r.induction().minimumHeat()));
            b.note(I18n.getStringParams("mate.emi.nominal", r.durationTicks(), r.energyPerTick()));
        } else if (r.generatedEnergy() > 0) {
            b.note(I18n.getStringParams("mate.emi.generated", r.durationTicks(), r.generatedEnergy()));
        } else view.cost(r.durationTicks(), r.energyPerTick());
        var c = r.conditions();
        if (c.active()) {
            List<String> targets = new ArrayList<>();
            if (c.kelvin() > 0) targets.add(c.kelvin() + " K");
            if (c.pascal() > 0) targets.add(c.pascal() + " Pa");
            if (c.volts() > 0) targets.add(c.volts() + " V");
            b.note(I18n.getStringParams("mate.phase.target", String.join(" · ", targets)));
            if (c.startupTicks() > 0) b.note(I18n.getStringParams("mate.phase.start",
                    c.startupTicks(), c.startupTicks() * AssemblerRecipe.Conditions.STARTUP_RE_PER_TICK));
            if (c.kelvin() == 77 || c.kelvin() == 90) b.note(I18n.getString("mate.phase.coolant"));
            if (c.volts() == 2048 && r.id().equals("diamond")) b.note(I18n.getString("mate.phase.reuse"));
        }
        return view.layout();
    }

    static GuideLayout of(Block machine, ProcessingRecipe r) {
        var view = new MachineGuideRecipe(machine,
                List.of(new AlloyIngredient(r.inputItem(), r.inputSubtype(), r.inputCount())), List.of(r.output()));
        view.cost(r.durationTicks(), machine == MATEBlocks.crusher ? CrusherTile.ENERGY_PER_TICK : 0);
        return view.layout();
    }

    static GuideLayout of(AlloyRecipe r) {
        var view = new MachineGuideRecipe(MATEBlocks.basicAlloyFurnace, r.inputs(), List.of(r.output()));
        view.cost(r.durationTicks(), 0);
        if (r.minHeatLevel() > 0) view.diagram.note(I18n.getStringParams("mate.emi.min_heat", r.minHeatLevel()));
        return view.layout();
    }

    static GuideLayout of(GraviticRecipe r) {
        var view = new MachineGuideRecipe(MATEBlocks.graviticCollapserController, r.inputs(), r.outputs());
        if (r.fluidInput() != null) view.inputs.add(fluid(r.fluidInput(), r.fluidAmount()));
        view.diagram.note(I18n.getString(GraviticTier.translationKey(r.minTier())))
                .note(I18n.getStringParams("mate.emi.gravitic.energy", r.totalEnergy()));
        return view.layout();
    }

    static GuideLayout of(RefineryRecipe r) {
        var view = new MachineGuideRecipe(MATEBlocks.refineryController, List.of(),
                r.hasItemOutput() ? List.of(r.outputItem()) : List.of());
        view.inputs.add(fluid(r.inputFluid(), r.inputAmount()));
        if (r.outputFluid() != null) view.outputs.add(fluid(r.outputFluid(), r.outputFluidAmount()));
        view.cost(r.durationTicks(), r.energyPerTick());
        return view.layout();
    }

    static GuideLayout of(AnvilPlateRecipes.Recipe r) {
        var b = GuideLayout.builder().title(I18n.getString("emi.category.machines_are_too_easy.falling_anvil"))
                .input(0, 0, new ItemStack(r.ingot())).arrow(28, 0).output(60, 0, new ItemStack(r.plate()))
                .note(I18n.getString("mate.emi.falling_anvil"));
        if (r.chance() < 1) b.note(I18n.getStringParams("mate.emi.chance", Math.round(r.chance() * 100)));
        return b.layout();
    }
}
