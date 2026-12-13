package com.pixulse.machines.client.emi;

import com.pixulse.machines.client.emi.MultiblockEmiRecipe.ControlButton;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ResourceLocation;
import shims.java.net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

final class WindmillEmiRecipe extends BasicEmiRecipe {
    private static final String TEXT = "mate.emi.multiblock.";

    WindmillEmiRecipe(EmiRecipeCategory category, ResourceLocation id) {
        super(category, id, 176, 122);
        outputs = List.of(EmiStack.of(MATEBlocks.windmillRotor));
        inputs = List.of(EmiStack.of(MATEBlocks.windmillRotor),
                EmiStack.of(MATEItems.woolSail, WindmillRotorTile.MAX_SAILS));
    }

    // The controller indexes the guide in recipe lookup, but is not a craftable result.
    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public boolean hideCraftable() {
        return true;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        var layout = new MachinePattern.Layout(getId(), 'C', List.of(List.of("C")),
                Map.of('C', MATEBlocks.windmillRotor), Map.of('C', TEXT + "wind_1"), false);
        var view = widgets.add(new MultiblockGuide(new Bounds(3, 16, 92, 85), layout));
        view.addTabs(widgets);
        widgets.addText(Text.translatable(TEXT + "wind_title"), width / 2, 3, 0xff303336, false)
                .horizontalAlign(TextWidget.Alignment.CENTER);
        widgets.add(new ControlButton(99, 22, 14, Text.literal("-"),
                () -> view.sails() > 1, () -> view.setSails(view.sails() - 1)));
        widgets.add(new ControlButton(157, 22, 14, Text.literal("+"),
                () -> view.sails() < WindmillRotorTile.MAX_SAILS, () -> view.setSails(view.sails() + 1)));
        widgets.addDrawable(115, 22, 40, 14, (draw, x, y, delta) ->
                EmiDrawContext.wrap(draw).drawCenteredText(Text.literal(view.sails() + " / " + WindmillRotorTile.MAX_SAILS),
                        20, 3, 0xff303336));
        widgets.addText(Text.translatable(TEXT + "materials"), 135, 49, 0xff43474b, false)
                .horizontalAlign(TextWidget.Alignment.CENTER);
        widgets.addSlot(inputs.get(0), 117, 63);
        widgets.add(new SlotWidget(inputs.get(1), 135, 63) {
            @Override
            public EmiStack getStack() {
                return EmiStack.of(MATEItems.woolSail, view.sails());
            }
        });
        widgets.addDrawable(99, 105, 72, 14, (draw, x, y, delta) -> {
            EmiDrawContext ctx = EmiDrawContext.wrap(draw);
            ctx.fill(0, 0, 72, 14, 0xff26363b);
            ctx.resetColor();
            ctx.drawCenteredText(Text.literal(view.sails() * WindmillRotorTile.ENERGY_PER_SAIL + " RE/t"),
                    36, 3, 0xff92e4cf);
        }).tooltip((x, y) -> MultiblockGuide.tips(TEXT + "wind_6"));
    }
}
