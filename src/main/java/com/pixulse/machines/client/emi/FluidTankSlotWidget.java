package com.pixulse.machines.client.emi;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.runtime.EmiDrawContext;
import shims.java.net.minecraft.client.gui.DrawContext;

public final class FluidTankSlotWidget extends SlotWidget {
    private final int width;
    private final int height;
    private final long capacity;

    public FluidTankSlotWidget(EmiIngredient stack, int x, int y, int width, int height, long capacity) {
        super(stack, x, y);
        this.width = width;
        this.height = height;
        this.capacity = Math.max(1L, capacity);
    }

    @Override
    public Bounds getBounds() {
        return new Bounds(x, y, width, height);
    }

    @Override
    public void drawBackground(DrawContext draw, int mouseX, int mouseY, float delta) {
        if (!drawBack) {
            return;
        }
        EmiDrawContext ctx = EmiDrawContext.wrap(draw);
        ctx.fill(x, y, width - 1, 1, 0xFF373737);
        ctx.fill(x, y, 1, height - 1, 0xFF373737);
        ctx.fill(x + 1, y + height - 1, width - 1, 1, 0xFFFFFFFF);
        ctx.fill(x + width - 1, y + 1, 1, height - 1, 0xFFFFFFFF);
        ctx.fill(x + 1, y + 1, width - 2, height - 2, 0xFF1E1E22);
    }

    @Override
    public void drawStack(DrawContext draw, int mouseX, int mouseY, float delta) {
        int innerW = Math.max(0, width - 2);
        int innerH = Math.max(0, height - 2);
        if (innerW <= 0 || innerH <= 0) {
            return;
        }

        FluidEmiStack fluidStack = findFluidStack();
        if (fluidStack != null) {
            int fillH = Math.max(4, Math.min(innerH,
                    Math.round(innerH * (fluidStack.getAmount() / (float) capacity))));
            FluidEmiStack.renderFluidTiled(draw, fluidStack.fluid(),
                    x + 1, y + 1 + (innerH - fillH), innerW, fillH);
        }

        EmiDrawContext ctx = EmiDrawContext.wrap(draw);
        ctx.fill(x + 1, y + 1 + innerH / 4, innerW, 1, 0x55FFFFFF);
        ctx.fill(x + 1, y + 1 + innerH / 2, innerW, 1, 0x55FFFFFF);
        ctx.fill(x + 1, y + 1 + (innerH * 3) / 4, innerW, 1, 0x55FFFFFF);
    }

    private FluidEmiStack findFluidStack() {
        for (EmiStack candidate : getStack().getEmiStacks()) {
            if (candidate instanceof FluidEmiStack fluidStack && !fluidStack.isEmpty()) {
                return fluidStack;
            }
        }
        return null;
    }
}
