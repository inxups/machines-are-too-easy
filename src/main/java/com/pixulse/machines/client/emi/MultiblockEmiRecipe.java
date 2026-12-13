package com.pixulse.machines.client.emi;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.blueprint.MultiblockBlueprint;
import com.pixulse.machines.client.blueprint.MultiblockBlueprintManager;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.runtime.EmiDrawContext;
import net.minecraft.Block;
import net.minecraft.Minecraft;
import net.minecraft.ResourceLocation;
import org.lwjgl.opengl.GL11;
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

class MultiblockEmiRecipe extends BasicEmiRecipe {
    static final String TEXT = "mate.emi.multiblock.";
    private static final int SLOT = 18;
    private static final Bounds PREVIEW = new Bounds(3, 16, 92, 85);
    private static final int LAYER_Y = 105;
    private static final int MATERIALS_CENTER = 135;

    private final MachinePattern.Layout layout;
    private final EmiStack controller;
    private final List<EmiStack> materials;
    private final FrameStacks frames;

    MultiblockEmiRecipe(EmiRecipeCategory category, MachinePattern.Layout layout) {
        super(category, new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "/multiblock/" + layout.id().getResourcePath()),
                176, 122);
        this.layout = layout;
        controller = EmiStack.of(layout.controller());
        outputs = List.of(controller);

        Parts parts = countParts(layout);
        int frameCount = parts.frames();
        frames = frameCount == 0 ? null : new FrameStacks(EmiStack.of(MATEBlocks.basicMachineStructure, frameCount),
                EmiStack.of(MATEBlocks.advancedMachineFrame, frameCount));
        materials = parts.fixed();
        List<EmiIngredient> ingredients = new ArrayList<>(materials);
        if (frames != null) {
            ingredients.add(EmiIngredient.of(List.of(frames.basicCell(), frames.advancedCell()), frameCount));
        }
        inputs = List.copyOf(ingredients);
    }

    record Parts(List<EmiStack> fixed, int frames) {}

    static Parts countParts(MachinePattern.Layout layout) {
        Map<Block, Integer> counts = new LinkedHashMap<>();
        int frames = 0;
        for (var layer : layout.layers()) {
            for (String row : layer) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == '.' || symbol == ' ') continue;
                    if (layout.isFrame(symbol)) {
                        frames++;
                    } else {
                        counts.merge(layout.parts().get(symbol), 1, Integer::sum);
                    }
                }
            }
        }
        return new Parts(counts.entrySet().stream()
                .map(entry -> EmiStack.of(entry.getKey(), entry.getValue())).toList(), frames);
    }

    // Index the controller for recipe lookup without creating a circular crafting tree.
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
        MultiblockGuide view = widgets.add(new MultiblockGuide(PREVIEW, layout));
        view.addTabs(widgets);
        view.addLayerControls(widgets);
        Text title = layout.controller() == MATEBlocks.kineticFlywheel
                ? Text.translatable(TEXT + "flywheel_title", KineticFlywheelTile.CAPACITY / 1000, KineticFlywheelTile.RATE)
                : controller.getName();
        widgets.addDrawable(0, 0, width, 15, (draw, x, y, delta) ->
                drawLabel(EmiDrawContext.wrap(draw), title, width / 2, 3, width - 8, false));

        int count = materials.size() + (frames == null ? 0 : 1);
        int columns = count == 4 ? 2 : count == 7 || count == 8 ? 4 : 3;
        int rows = (count + columns - 1) / columns;
        int firstY = 46 + ((frames == null ? 3 : 2) - rows) * 7;
        widgets.addText(Text.translatable(TEXT + "materials"), MATERIALS_CENTER, firstY - 12, 0xff43474b, false)
                .horizontalAlign(TextWidget.Alignment.CENTER);
        for (int i = 0; i < materials.size(); i++) {
            widgets.addSlot(materials.get(i), slotX(i, columns, count), firstY + i / columns * SLOT);
        }
        addBlueprintButton(widgets, () -> layout, () -> title, view::advancedFrame);
        if (frames != null) {
            widgets.add(new SlotWidget(EmiStack.EMPTY, slotX(count - 1, columns, count), firstY + (count - 1) / columns * SLOT) {
                @Override
                public EmiStack getStack() {
                    return view.advancedFrame() ? frames.advanced() : frames.basic();
                }
            });
            widgets.add(new ControlButton(MATERIALS_CENTER - 36, 87, 72,
                    () -> Text.translatable(TEXT + "swap_frame"), () -> true, view::advancedFrame,
                    () -> MultiblockGuide.tips(TEXT + "uniform_frame"), view::swapFrame));
        }
    }

    static void addBlueprintButton(WidgetHolder widgets, Supplier<MachinePattern.Layout> selected,
                                   Supplier<Text> title, BooleanSupplier advanced) {
        widgets.add(new ControlButton(
                MATERIALS_CENTER - 36,
                LAYER_Y,
                72,
                () -> MultiblockBlueprintManager.isActive(selected.get().id())
                        ? Text.translatable(TEXT + "blueprint_cancel")
                        : Text.translatable(TEXT + "blueprint"),
                () -> true,
                () -> MultiblockBlueprintManager.isActive(selected.get().id()),
                () -> List.of(
                        TooltipComponent.of(Text.translatable(TEXT + "blueprint_tip_0").asOrderedText()),
                        TooltipComponent.of(Text.translatable(TEXT + "blueprint_tip_1").asOrderedText())),
                () -> {
                    if (MultiblockBlueprintManager.isActive(selected.get().id())) {
                        MultiblockBlueprintManager.clear();
                    } else {
                        MultiblockBlueprintManager.activate(MultiblockBlueprint.from(
                                selected.get(), title.get().getString(), advanced.getAsBoolean()));
                        Minecraft.getMinecraft().displayGuiScreen(null);
                    }
                }));
    }

    // Keep long translated names inside the recipe without shrinking the whole panel.
    private static void drawLabel(EmiDrawContext ctx, Text text, int x, int y, int width, boolean shadow) {
        int length = Minecraft.getMinecraft().fontRenderer.getStringWidth(text.asString());
        float scale = Math.min(1F, (float) width / Math.max(1, length));
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y + 4 * (1 - scale), 0);
            GL11.glScalef(scale, scale, 1);
            if (shadow) ctx.drawCenteredTextWithShadow(text, 0, 0);
            else ctx.drawCenteredText(text, 0, 0, 0xff303336);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static int slotX(int index, int columns, int count) {
        int rowStart = index / columns * columns;
        int rowSize = Math.min(columns, count - rowStart);
        return MATERIALS_CENTER - rowSize * SLOT / 2 + (index - rowStart) * SLOT;
    }

    private record FrameStacks(EmiStack basic, EmiStack advanced, EmiStack basicCell, EmiStack advancedCell) {
        FrameStacks(EmiStack basic, EmiStack advanced) {
            this(basic, advanced, basic.copy().setAmount(1), advanced.copy().setAmount(1));
        }
    }

    static final class ControlButton extends Widget {
        private final Bounds bounds;
        private final Supplier<Text> label;
        private final BooleanSupplier enabled;
        private final BooleanSupplier active;
        private final Supplier<List<TooltipComponent>> tooltip;
        private final Runnable action;

        ControlButton(int x, int y, int width, Text label, BooleanSupplier enabled, Runnable action) {
            this(x, y, width, () -> label, enabled, () -> false, null, action);
        }

        ControlButton(int x, int y, int width, Supplier<Text> label, BooleanSupplier enabled,
                      BooleanSupplier active, Supplier<List<TooltipComponent>> tooltip, Runnable action) {
            bounds = new Bounds(x, y, width, 14);
            this.label = label;
            this.enabled = enabled;
            this.active = active;
            this.tooltip = tooltip;
            this.action = action;
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void render(DrawContext draw, int mouseX, int mouseY, float delta) {
            EmiDrawContext context = EmiDrawContext.wrap(draw);
            boolean isEnabled = enabled.getAsBoolean();
            boolean isActive = active.getAsBoolean();
            boolean hovered = bounds.contains(mouseX, mouseY);
            int color;
            if (!isEnabled) {
                color = 0xff27272a;
            } else if (isActive) {
                color = hovered ? 0xff2f7870 : 0xff235c56;
            } else {
                color = hovered ? 0xff525257 : 0xff353539;
            }
            context.fill(bounds.x(), bounds.y(), bounds.width(), bounds.height(), color);
            context.resetColor();
            drawLabel(context, label.get(), bounds.x() + bounds.width() / 2, bounds.y() + 3,
                    bounds.width() - 3, true);
        }

        @Override
        public List<TooltipComponent> getTooltip(int mouseX, int mouseY) {
            return tooltip == null ? List.of() : tooltip.get();
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (button != 0 || !enabled.getAsBoolean()) {
                return false;
            }
            action.run();
            Minecraft.getMinecraft().sndManager.playSoundFX("random.click", 1, 1);
            return true;
        }
    }
}
