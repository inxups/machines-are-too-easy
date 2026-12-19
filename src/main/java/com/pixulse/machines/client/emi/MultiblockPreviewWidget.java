package com.pixulse.machines.client.emi;

import com.inxups.inxvscore.client.preview.StructureViewer;
import com.pixulse.machines.client.renderer.MultiblockPreview;
import com.pixulse.machines.client.blueprint.MultiblockBlueprint;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import org.lwjgl.input.Mouse;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

final class MultiblockPreviewWidget {
    private final List<MachinePattern.Layout> layouts;
    final StructureViewer viewer;
    private int lastX, lastY;
    int sails = WindmillRotorTile.MAX_SAILS;

    MultiblockPreviewWidget(Bounds bounds, List<MachinePattern.Layout> layouts) {
        this.layouts = List.copyOf(layouts);
        viewer = new StructureViewer(layouts.stream().map(layout -> {
            var preview = MultiblockPreview.create(MultiblockBlueprint.from(layout), () -> sails);
            preview.viewport().bounds(bounds.x(), bounds.y(), bounds.width(), bounds.height());
            return preview;
        }).toList());
        viewer.assembled(true);
    }

    MachinePattern.Layout layout() { return layouts.get(viewer.variant()); }

    boolean mouseClicked(int x, int y, int button) {
        lastX = x;
        lastY = y;
        return viewer.click(x, y, button);
    }

    void draw(int mouseX, int mouseY) {
        if (!Mouse.isButtonDown(0)) viewer.release();
        viewer.drag(mouseX - lastX, mouseY - lastY);
        lastX = mouseX;
        lastY = mouseY;
        viewer.draw();
    }

    List<TooltipComponent> tooltip(int mouseX, int mouseY) {
        if (viewer.rotating()) return List.of();
        if (viewer.assembled()) return List.of(TooltipComponent.of(Text.translatable("mate.emi.multiblock.camera").asOrderedText()));
        var hovered = viewer.preview().pick(mouseX, mouseY);
        if (hovered == null) return List.of();
        var result = new ArrayList<>(EmiStack.of(hovered.block()).getTooltip());
        String hint = layout().hints().get(hovered.symbol());
        if (hint != null) result.add(TooltipComponent.of(Text.translatable(hint).asOrderedText()));
        return result;
    }
}
