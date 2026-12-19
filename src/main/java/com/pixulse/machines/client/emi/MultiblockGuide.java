package com.pixulse.machines.client.emi;

import com.inxups.inxvscore.client.preview.StructureViewer;
import com.pixulse.machines.client.emi.MultiblockEmiRecipe.ControlButton;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.runtime.EmiDrawContext;
import org.lwjgl.opengl.GL11;
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

import static com.pixulse.machines.client.emi.MultiblockEmiRecipe.TEXT;

/** Per-screen state shared by the assembled model, construction view, layer map and projection. */
final class MultiblockGuide extends Widget {
    private enum Mode { MODEL, BUILD, GRID, HELP }

    private final Bounds bounds;
    private final MultiblockPreviewWidget preview;
    final StructureViewer viewer;
    private Mode overlay;
    private boolean layerSelected;
    private final List<Cell> grid = new ArrayList<>();

    MultiblockGuide(Bounds bounds, MachinePattern.Layout layout) {
        this(bounds, List.of(layout));
    }

    MultiblockGuide(Bounds bounds, List<MachinePattern.Layout> layouts) {
        this.bounds = bounds;
        preview = new MultiblockPreviewWidget(bounds, layouts);
        viewer = preview.viewer;
    }

    void select(int index) {
        viewer.select(index);
        layerSelected = false;
        show(mode());
    }

    MachinePattern.Layout layout() { return preview.layout(); }
    boolean advancedFrame() { return viewer.material() == 1; }
    int sails() { return preview.sails; }
    void setSails(int sails) { preview.sails = sails; }

    void swapFrame() {
        viewer.nextMaterial();
        if (overlay == null) layerSelected = true;
        rebuildGrid();
    }

    private Mode mode() {
        if (overlay != null) return overlay;
        return viewer.assembled() ? Mode.MODEL : Mode.BUILD;
    }

    private void show(Mode mode) {
        overlay = mode == Mode.GRID || mode == Mode.HELP ? mode : null;
        if (mode == Mode.GRID && !layerSelected) viewer.layers(1);
        else viewer.assembled(mode == Mode.MODEL);
        layerSelected |= mode == Mode.GRID || mode == Mode.BUILD;
        rebuildGrid();
    }

    void addTabs(WidgetHolder widgets) {
        if (layout().controller() == MATEBlocks.windmillRotor) {
            tab(widgets, 3, 54, Mode.MODEL, Text.translatable(TEXT + "model"));
            tab(widgets, 59, 36, Mode.HELP, Text.literal("?"));
        } else {
            tab(widgets, 3, 27, Mode.MODEL, Text.translatable(TEXT + "model"));
            tab(widgets, 32, 17, Mode.BUILD, Text.literal("3D"));
            tab(widgets, 51, 26, Mode.GRID, Text.translatable(TEXT + "grid"));
            tab(widgets, 79, 16, Mode.HELP, Text.literal("?"));
        }
    }

    private void tab(WidgetHolder widgets, int x, int width, Mode target, Text label) {
        widgets.add(new ControlButton(x, 105, width, () -> label, () -> true, () -> mode() == target,
                () -> tips(TEXT + "tab_" + target.name().toLowerCase(java.util.Locale.ROOT)), () -> show(target)));
    }

    private void step(int direction) {
        if (overlay != Mode.GRID) overlay = null;
        if (layerSelected) viewer.stepLayer(direction);
        else viewer.layers(direction > 0 ? 1 : viewer.preview().layout().height());
        layerSelected = true;
        rebuildGrid();
    }

    void addLayerControls(WidgetHolder widgets) {
        var plan = viewer.preview().layout();
        widgets.add(new ControlButton(99, 16, 14, Text.literal("-"),
                () -> !layerMode() || viewer.layers() > 1, () -> step(-1)));
        widgets.add(new ControlButton(157, 16, 14, Text.literal("+"),
                () -> !layerMode() || viewer.layers() < plan.height(), () -> step(1)));
        widgets.add(new ControlButton(115, 16, 40,
                () -> Text.literal(layerMode() ? viewer.layers() + " / " + plan.height()
                        : plan.width() + "x" + plan.depth() + "x" + plan.height()),
                () -> true, () -> mode() == Mode.BUILD && viewer.spread(),
                () -> tips(TEXT + (mode() == Mode.BUILD ? "spread" : "show_build")), () -> {
                    if (mode() == Mode.BUILD) viewer.toggleSpread();
                    else show(Mode.BUILD);
                }));
    }

    private boolean layerMode() {
        return mode() == Mode.BUILD || mode() == Mode.GRID;
    }

    private boolean isWheel() { return layout().controller() == MATEBlocks.waterWheel; }

    private void rebuildGrid() {
        grid.clear();
        if (mode() != Mode.GRID) return;
        var plan = viewer.preview().layout();
        // A wheel stands upright. Other structures are viewed from above, facing the controller.
        int rows = isWheel() ? plan.height() : plan.depth();
        int columns = plan.width();
        int step = Math.min(32, Math.min((bounds.width() - 6) / columns,
                (bounds.height() - (isWheel() ? 6 : 17)) / rows));
        int left = bounds.x() + (bounds.width() - step * columns) / 2;
        int top = bounds.y() + (bounds.height() - (isWheel() ? 0 : 11) - step * rows) / 2;
        var blocks = new net.minecraft.Block[rows][columns];
        for (var cell : plan.cells()) {
            if (!isWheel() && cell.y() != viewer.layers() - 1) continue;
            blocks[isWheel() ? cell.y() : cell.z()][cell.x()] = cell.block();
        }
        for (int row = 0; row < rows; row++) {
            int y = isWheel() ? rows - 1 - row : viewer.layers() - 1;
            int z = isWheel() ? 0 : rows - 1 - row;
            String line = layout().layers().get(y).get(z);
            for (int col = 0; col < columns; col++) {
                char symbol = line.charAt(columns - 1 - col);
                var block = blocks[rows - 1 - row][columns - 1 - col];
                grid.add(new Cell(new Bounds(left + col * step, top + row * step, step - 1, step - 1),
                        block == null ? null : EmiStack.of(block), symbol, symbol == layout().anchor()));
            }
        }
    }

    @Override public Bounds getBounds() { return bounds; }

    @Override
    public boolean mouseClicked(int x, int y, int button) {
        return overlay == null && preview.mouseClicked(x, y, button);
    }

    @Override
    public void render(DrawContext draw, int x, int y, float delta) {
        EmiDrawContext ctx = EmiDrawContext.wrap(draw);
        ctx.fill(bounds.x(), bounds.y(), bounds.width(), bounds.height(), 0xff151d22);
        ctx.fill(bounds.x() + 1, bounds.y() + 1, bounds.width() - 2, bounds.height() - 2, 0xff263138);
        ctx.resetColor();
        switch (mode()) {
            case MODEL, BUILD -> preview.draw(x, y);
            case GRID -> {
                for (Cell cell : grid) cell.draw(ctx, x, y);
                if (!isWheel()) ctx.drawCenteredText(Text.translatable(TEXT + "front"),
                        bounds.x() + bounds.width() / 2, bounds.bottom() - 12, 0xff92e4cf);
            }
            case HELP -> drawHelp(ctx);
        }
    }

    private void drawHelp(EmiDrawContext ctx) {
        boolean wind = layout().controller() == MATEBlocks.windmillRotor;
        int left = bounds.x() + 5;
        if (wind) {
            for (int i = 0; i < 6; i++) {
                ctx.drawText(Text.translatable(TEXT + "wind_" + i), left, bounds.y() + 8 + i * 12,
                        i % 3 == 0 ? 0xff92e4cf : 0xffe6eaed);
            }
            return;
        }
        String prefix = TEXT + (isWheel() ? "wheel_help_" : "help_");
        int padding = isWheel() ? 7 : 3;
        for (int i = 0; i < 9; i++) {
            int color = i % 3 == 0 ? 0xff92e4cf : 0xffe6eaed;
            int lineY = isWheel() ? i * 9 + i / 3 * 4 : i * 9;
            ctx.drawText(Text.translatable(prefix + i), left, bounds.y() + padding + lineY, color);
        }
    }

    @Override
    public List<TooltipComponent> getTooltip(int x, int y) {
        if (mode() == Mode.HELP) return List.of();
        if (mode() != Mode.GRID) return preview.tooltip(x, y);
        for (Cell cell : grid) {
            if (!cell.bounds.contains(x, y)) continue;
            if (cell.stack == null) return cell.symbol == '.' ? tips(TEXT + "air") : List.of();
            var tooltip = new ArrayList<>(cell.stack.getTooltip());
            String hint = layout().hints().get(cell.symbol);
            if (hint != null) tooltip.addAll(tips(hint));
            return tooltip;
        }
        return List.of();
    }

    static List<TooltipComponent> tips(String key) {
        return List.of(TooltipComponent.of(Text.translatable(key).asOrderedText()));
    }

    private record Cell(Bounds bounds, EmiStack stack, char symbol, boolean controller) {
        void draw(EmiDrawContext ctx, int x, int y) {
            int color = stack == null ? 0xff333e45 : controller ? 0xff5ab5aa : 0xffaeb9bc;
            if (stack != null && bounds.contains(x, y)) color = 0xfff3db9c;
            ctx.fill(bounds.x(), bounds.y(), bounds.width(), bounds.height(), color);
            ctx.resetColor();
            if (stack == null) {
                if (symbol == '.') ctx.fill(bounds.x() + bounds.width() / 2 - 1,
                        bounds.y() + bounds.height() / 2 - 1, 2, 2, 0xff86969c);
                return;
            }
            float side = bounds.width() - 1;
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(bounds.x() + 0.5F, bounds.y() + 0.5F, 0);
                GL11.glScalef(side / 16F, side / 16F, 1);
                ctx.drawStack(stack, 0, 0);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }
}
