package com.pixulse.machines.client.emi;

import com.pixulse.machines.machine.WindmillRotorTile;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ResourceLocation;
import shims.java.net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

final class WindmillEmiRecipe extends BasicEmiRecipe {
    private static final String TEXT = "mate.emi.multiblock.";

    WindmillEmiRecipe(EmiRecipeCategory category, ResourceLocation id) {
        super(category, id, 176, 122);
        inputs = List.of(EmiStack.of(MATEBlocks.windmillRotor),
                EmiStack.of(MATEItems.woolSail, WindmillRotorTile.MAX_SAILS));
    }

    @Override
    public boolean hideCraftable() {
        return true;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addText(Text.translatable(TEXT + "wind_title"), width / 2, 2, -1, true)
                .horizontalAlign(TextWidget.Alignment.CENTER);
        widgets.add(new MultiblockPreviewWidget(new Bounds(2, 15, 80, 84), List.of(List.of("C")),
                Map.of('C', MATEBlocks.windmillRotor), Map.of('C', Text.translatable(TEXT + "wind_1"))));
        widgets.addSlot(inputs.get(0), 109, 15);
        widgets.addSlot(inputs.get(1), 131, 15);
        for (int i = 0; i < 6; i++) {
            widgets.addText(Text.translatable(TEXT + "wind_" + i), 130, 36 + i * 11, -1, true)
                    .horizontalAlign(TextWidget.Alignment.CENTER);
        }
        widgets.addText(Text.translatable(TEXT + "wind_6"), width / 2, 107, 0xff81d8c8, true)
                .horizontalAlign(TextWidget.Alignment.CENTER);
    }
}
