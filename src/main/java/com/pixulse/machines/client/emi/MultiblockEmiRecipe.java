package com.pixulse.machines.client.emi;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.blueprint.MultiblockBlueprint;
import com.pixulse.machines.client.blueprint.MultiblockBlueprintManager;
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
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class MultiblockEmiRecipe extends BasicEmiRecipe {
    private static final String TEXT = "mate.emi.multiblock.";
    private static final int SLOT = 18;
    private static final Bounds PREVIEW = new Bounds(3, 14, 92, 88);
    private static final int LAYER_Y = 105;
    private static final int MATERIALS_CENTER = 135;
    private static final int SLOT_Y = 45;

    private final ResourceLocation structureId;
    private final Block controllerBlock;
    private final EmiStack controller;
    private final List<List<String>> layers;
    private final Map<Character, Block> parts;
    private final Map<Character, Text> cellHints;
    private final List<EmiStack> materials;
    private final FrameStacks frames;

    // Match the eight equal-length rays checked by WaterWheelTile.assemble.
    static List<List<String>> wheelLayers(int radius) {
        List<List<String>> result = new ArrayList<>();
        for (int y = -radius; y <= radius; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = -radius; x <= radius; x++) {
                int distance = Math.max(Math.abs(x), Math.abs(y));
                if (distance == 0) row.append('C');
                else if (x != 0 && y != 0 && Math.abs(x) != Math.abs(y)) row.append('.');
                else row.append(distance == radius ? 'P' : 'S');
            }
            result.add(List.of(row.toString()));
        }
        return result;
    }

    MultiblockEmiRecipe(EmiRecipeCategory category, ResourceLocation structureId, Block controller,
                        List<List<String>> layers, Map<Character, Block> blocks, Map<Character, Text> cellHints) {
        super(category, new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "/multiblock/" + structureId.getResourcePath()),
                176, 122);
        this.structureId = structureId;
        this.controllerBlock = controller;
        this.controller = EmiStack.of(controller);
        this.layers = layers;
        this.cellHints = cellHints;
        Map<Character, Block> mappedParts = new LinkedHashMap<>(blocks);
        mappedParts.put('C', controller);
        parts = Map.copyOf(mappedParts);

        Map<Block, Integer> counts = new LinkedHashMap<>();
        int frameCount = 0;
        for (List<String> layer : layers) {
            for (String row : layer) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == 'F') {
                        frameCount++;
                    } else if (symbol != '.' && symbol != ' ') {
                        counts.merge(parts.get(symbol), 1, Integer::sum);
                    }
                }
            }
        }
        frames = frameCount == 0 ? null : new FrameStacks(EmiStack.of(MATEBlocks.basicMachineStructure, frameCount),
                EmiStack.of(MATEBlocks.advancedMachineFrame, frameCount));
        materials = counts.entrySet().stream()
                .map(entry -> EmiStack.of(entry.getKey(), entry.getValue()))
                .toList();
        List<EmiIngredient> ingredients = new ArrayList<>(materials);
        if (frames != null) {
            ingredients.add(EmiIngredient.of(List.of(frames.basicCell(), frames.advancedCell()), frameCount));
        }
        inputs = List.copyOf(ingredients);
    }

    @Override
    public boolean hideCraftable() {
        return true;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        MultiblockPreviewWidget preview = widgets.add(new MultiblockPreviewWidget(PREVIEW, layers, parts, cellHints));
        boolean wheel = controllerBlock == MATEBlocks.waterWheel;
        Text title = wheel ? Text.translatable(TEXT + "wheel_size", layers.size(), layers.size()) : controller.getName();
        widgets.addText(title, width / 2, 1, -1, true)
                .horizontalAlign(TextWidget.Alignment.CENTER);

        widgets.add(new ControlButton(PREVIEW.x(), LAYER_Y, 14, Text.literal("-"),
                () -> preview.visibleLayers() > 1, () -> preview.changeLayers(-1)));
        widgets.add(new ControlButton(PREVIEW.x() + PREVIEW.width() - 14, LAYER_Y, 14, Text.literal("+"),
                () -> preview.visibleLayers() < layers.size(), () -> preview.changeLayers(1)));
        widgets.addDrawable(PREVIEW.x() + 14, LAYER_Y, PREVIEW.width() - 28, 14, (draw, mouseX, mouseY, delta) ->
                EmiDrawContext.wrap(draw).drawCenteredTextWithShadow(
                        Text.translatable(TEXT + "visible_layers", preview.visibleLayers(), layers.size()),
                        (PREVIEW.width() - 28) / 2, 3));

        widgets.addText(Text.translatable(TEXT + "materials"), MATERIALS_CENTER, wheel || materials.size() > 3 ? 17 : 32, -1, true)
                .horizontalAlign(TextWidget.Alignment.CENTER);
        int count = materials.size() + (frames == null ? 0 : 1);
        boolean twoRows = count > 4;
        int firstRow = twoRows ? Math.min(4, (count + 1) / 2) : count;
        int materialX = MATERIALS_CENTER - firstRow * SLOT / 2;
        int materialY = wheel ? 29 : twoRows ? 29 : SLOT_Y;
        int placed = 0;
        for (EmiStack material : materials) {
            if (twoRows && placed++ == firstRow) {
                materialX = MATERIALS_CENTER - (count - firstRow) * SLOT / 2;
                materialY += SLOT;
            }
            widgets.addSlot(material, materialX, materialY);
            materialX += SLOT;
        }
        if (wheel) {
            for (int i = 0; i < 6; i++) {
                widgets.addText(Text.translatable(TEXT + "wheel_" + i), MATERIALS_CENTER, 49 + 9 * i, -1, true)
                        .horizontalAlign(TextWidget.Alignment.CENTER);
            }
        }

        widgets.add(new ControlButton(
                MATERIALS_CENTER - 36,
                LAYER_Y,
                72,
                () -> MultiblockBlueprintManager.isActive(structureId)
                        ? Text.translatable(TEXT + "blueprint_cancel")
                        : Text.translatable(TEXT + "blueprint"),
                () -> true,
                () -> MultiblockBlueprintManager.isActive(structureId),
                () -> List.of(
                        TooltipComponent.of(Text.translatable(TEXT + "blueprint_tip_0").asOrderedText()),
                        TooltipComponent.of(Text.translatable(TEXT + "blueprint_tip_1").asOrderedText())),
                () -> {
                    if (MultiblockBlueprintManager.isActive(structureId)) {
                        MultiblockBlueprintManager.clear();
                    } else {
                        MultiblockBlueprintManager.activate(MultiblockBlueprint.from(
                                structureId, title.getString(), controllerBlock, layers, parts,
                                frames != null, preview.advancedFrame()));
                        Minecraft.getMinecraft().displayGuiScreen(null);
                    }
                }));

        if (frames != null) {
            widgets.add(new SlotWidget(EmiStack.EMPTY, materialX, materialY) {
                @Override
                public EmiStack getStack() {
                    return preview.advancedFrame() ? frames.advanced() : frames.basic();
                }
            });
            widgets.add(new ControlButton(MATERIALS_CENTER - 36, 67, 72, Text.translatable(TEXT + "swap_frame"),
                    () -> true, preview::swapFrame));
            widgets.addText(Text.translatable(TEXT + "uniform_frame"), MATERIALS_CENTER, 84, -1, true)
                    .horizontalAlign(TextWidget.Alignment.CENTER);
            if (controllerBlock == MATEBlocks.oilGeneratorController) {
                widgets.addText(Text.translatable(TEXT + "oil_short"), MATERIALS_CENTER, 95, -1, true)
                        .horizontalAlign(TextWidget.Alignment.CENTER);
            }
        }
    }

    private record FrameStacks(EmiStack basic, EmiStack advanced, EmiStack basicCell, EmiStack advancedCell) {
        FrameStacks(EmiStack basic, EmiStack advanced) {
            this(basic, advanced, basic.copy().setAmount(1), advanced.copy().setAmount(1));
        }
    }

    private static final class ControlButton extends Widget {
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
            context.drawCenteredTextWithShadow(label.get(), bounds.x() + bounds.width() / 2, bounds.y() + 3);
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
