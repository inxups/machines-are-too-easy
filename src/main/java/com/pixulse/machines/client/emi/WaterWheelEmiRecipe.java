package com.pixulse.machines.client.emi;

import com.pixulse.machines.client.blueprint.MultiblockBlueprintManager;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.waterwheel.WaterWheelStructure;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.runtime.EmiDrawContext;
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.text.Text;

import java.util.List;
import java.util.Map;
import java.util.IdentityHashMap;

final class WaterWheelEmiRecipe extends MultiblockEmiRecipe {
    private static final Bounds VIEW = new Bounds(3, 3, 92, 98);
    private static final String WHEEL = TEXT + "wheel_";
    private final List<MachinePattern.Layout> variants;
    private final Map<MachinePattern.Layout, List<EmiStack>> materials = new IdentityHashMap<>();

    WaterWheelEmiRecipe(EmiRecipeCategory category, List<MachinePattern.Layout> layouts) {
        // Radii register in ascending order. Index the largest so even spokes find the guide.
        super(category, layouts.get(layouts.size() - 1));
        variants = List.copyOf(layouts);
        for (var layout : variants) materials.put(layout, countParts(layout).fixed());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // Keep the selection local to this screen, even when EMI opens a second lookup.
        var initial = variants.stream().filter(v -> MultiblockBlueprintManager.isActive(v.id()))
                .findFirst().orElse(variants.get(variants.size() / 2));
        MultiblockGuide view = widgets.add(new MultiblockGuide(VIEW, initial));
        int step = 72 / variants.size();
        for (int i = 0; i < variants.size(); i++) {
            var option = variants.get(i);
            int size = option.layers().size();
            Text label = Text.literal(size + "x" + size);
            widgets.add(new ControlButton(100 + i * step, 22, step - 2, () -> label,
                    () -> true, () -> view.layout() == option, null, () -> view.select(option)));
        }
        widgets.addDrawable(99, 3, 72, 14, (draw, mouseX, mouseY, delta) ->
                EmiDrawContext.wrap(draw).drawCenteredText(Text.translatable(WHEEL + "title"), 36, 4, 0xff303336));
        widgets.addDrawable(99, 41, 72, 30, (draw, mouseX, mouseY, delta) -> {
            EmiDrawContext ctx = EmiDrawContext.wrap(draw);
            ctx.fill(1, 0, 70, 15, 0xff26363b);
            ctx.resetColor();
            int rate = WaterWheelStructure.capacity(view.layout().layers().size() / 2);
            ctx.drawCenteredText(Text.translatable(WHEEL + "max", rate), 36, 3, 0xff92e4cf);
            ctx.drawCenteredText(Text.translatable(TEXT + "materials"), 36, 21, 0xff43474b);
        });
        for (int i = 0; i < inputs.size(); i++) {
            int index = i;
            widgets.add(new SlotWidget(EmiStack.EMPTY, 0, 0) {
                @Override
                public Bounds getBounds() {
                    int count = materials.get(view.layout()).size();
                    return index >= count ? Bounds.EMPTY : new Bounds(135 - count * 9 + index * 18, 75, 18, 18);
                }

                @Override
                public EmiStack getStack() {
                    var items = materials.get(view.layout());
                    return index < items.size() ? items.get(index) : EmiStack.EMPTY;
                }

                @Override
                public void render(DrawContext draw, int mouseX, int mouseY, float delta) {
                    if (index < materials.get(view.layout()).size()) super.render(draw, mouseX, mouseY, delta);
                }
            });
        }
        view.addTabs(widgets);
        addBlueprintButton(widgets, view::layout,
                () -> Text.translatable(WHEEL + "size", view.layout().layers().size(), view.layout().layers().size()), () -> false);
    }
}
