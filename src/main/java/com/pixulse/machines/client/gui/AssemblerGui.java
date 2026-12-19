package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.assembler.AssemblerContainer;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.assembler.InductionHeat;
import com.pixulse.machines.recipe.AssemblerRecipe;
import net.minecraft.ItemStack;
import net.minecraft.EntityPlayer;
import org.lwjgl.input.Mouse;
import net.minecraft.I18n;
import net.minecraft.Slot;

import java.util.List;

public final class AssemblerGui extends CoreContainerGui {
    private final AssemblerContainer assembler;

    public AssemblerGui(EntityPlayer player, AssemblerTile tile) {
        this(new AssemblerContainer(player, tile));
    }

    private AssemblerGui(AssemblerContainer assembler) {
        super(assembler, 176, 176);
        this.assembler = assembler;
    }

    @Override
    protected String getGuiTitle() {
        return fitLabel(I18n.getString(assembler.titleKey()), 110);
    }

    public MATEFluid hoveredTankFluid(int mouseX, int mouseY) {
        return isMouseInLocalRect(28, 20, 13, 52, mouseX, mouseY) && assembler.fluidAmount() > 0
                ? assembler.fluid()
                : null;
    }

    public int hoveredTankFluidAmount(int mouseX, int mouseY) {
        return hoveredTankFluid(mouseX, mouseY) != null ? assembler.fluidAmount() : 0;
    }

    @Override
    protected boolean showSlotBackground(Slot slot) {
        return !assembler.recoverySlot(slot.slotNumber) || slot.getHasStack();
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (assembler.recoverySlot(slot.slotNumber)) return SlotStyle.OUTPUT;
        if (assembler.induction()) return slot.slotNumber == 3 ? SlotStyle.OUTPUT : SlotStyle.NORMAL;
        if (slot.slotNumber >= AssemblerTile.SLOT_OUTPUT && slot.slotNumber < assembler.machineSlots()) {
            return SlotStyle.OUTPUT;
        }
        if (slot.slotNumber == AssemblerTile.SLOT_FLUID_IN) {
            return SlotStyle.ACCENT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        boolean active = assembler.program() > 0;
        menuButton(120, 4, 48, 14, active ? I18n.getString("mate.feed.lock") + " " + assembler.batches() + "x"
                : I18n.getString("mate.feed.menu"), active, mouseX, mouseY);
        if (assembler.induction()) {
            GuiRenderer.drawProgressBar(mc, guiLeft + 8, guiTop + 68, 140, 5,
                    assembler.heat() / 100F, GuiTheme.FLAME_FILL);
        } else {
            MATEFluid fluid = assembler.fluid();
            float ratio = assembler.fluidAmount() / (float) assembler.fluidCapacity();
            GuiRenderer.drawFluidBar(mc, guiLeft + 28, guiTop + 20, 13, 52, ratio, fluid, FluidSprites::drawTiled);
        }

        float progressRatio = assembler.progressTotal() > 0
                ? assembler.progress() / (float) assembler.progressTotal()
                : 0.0F;
        GuiRenderer.drawProgressArrow(mc, guiLeft + 105.0F, guiTop + 40.0F, 22.0F, 12.0F, progressRatio);

        float energyRatio = assembler.energy() / (float) Math.max(1, assembler.energyCapacity());
        GuiRenderer.drawEnergyBar(mc, guiLeft + 155.0F, guiTop + 20.0F, 13.0F, 52.0F, energyRatio);
    }

    @Override
    protected boolean showInventoryLabel() { return !assembler.hasPanel(); }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        if (assembler.hasPanel()) {
            String meter = assembler.turbine() ? I18n.getString("mate.grid.turbine." + assembler.turbineMode()) : assembler.conditions();
            if (meter.isEmpty() && assembler.modeKey() != null) meter = I18n.getString(assembler.modeKey());
            if (meter.isEmpty() && assembler.program() > 0 && assembler.program() <= assembler.programs().size())
                meter = fitLabel(product(assembler.programs().get(assembler.program() - 1)), 156);
            guiFont.drawString(meter, 8, 82, GuiTheme.TEXT_PRIMARY);
            String rate = assembler.inputRate() + " RE/t";
            int x = 168 - guiFont.getStringWidth(rate);
            if (x > 12 + guiFont.getStringWidth(meter)) guiFont.drawString(rate, x, 82, GuiTheme.TEXT_MUTED);
        }
        if (!assembler.induction()) return;
        int heat = assembler.heat();
        String status = heat < assembler.minimumHeat()
                ? I18n.getStringParams("mate.gui.preheat", assembler.minimumHeat())
                : I18n.getStringParams("mate.gui.speed", InductionHeat.speedPercent(heat));
        guiFont.drawString(I18n.getStringParams("mate.gui.heat", heat) + "   " + status,
                8, 57, GuiTheme.TEXT_PRIMARY);
        guiFont.drawString(I18n.getStringParams("mate.gui.energy_rate", assembler.isRunning()
                ? assembler.activeEnergyPerTick() : 0), 8, 23, GuiTheme.TEXT_MUTED);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        if (isMouseInLocalRect(120, 4, 48, 14, mouseX, mouseY)) {
            int id = assembler.program();
            drawHoverTooltip(id > 0 && id <= assembler.programs().size() ? describe(assembler.programs().get(id - 1))
                    : List.of(I18n.getString("mate.feed.hint"), I18n.getString("mate.filter.endpoint")), mouseX, mouseY);
            return;
        }
        if (assembler.hasPanel() && (isMouseInLocalRect(8, 78, 160, 15, mouseX, mouseY)
                || isMouseInLocalRect(105, 40, 22, 12, mouseX, mouseY))) {
            var lines = new java.util.ArrayList<String>();
            if (assembler.turbine()) {
                lines.add(I18n.getString("mate.grid.turbine.click"));
                lines.add(I18n.getString(assembler.hasBrake() ? "mate.grid.brake.ready" : "mate.grid.brake.missing"));
            }
            if (assembler.type() != null && assembler.type().supplyVoltage() > 32)
                lines.add(I18n.getStringParams("mate.grid.supply", assembler.type().supplyVoltage()));
            if (assembler.type() != null && assembler.type().waterCooled())
                lines.add(I18n.getStringParams("mate.grid.cool", assembler.heatLoad()));
            if (assembler.coolingRate() > 0) lines.add(I18n.getStringParams("mate.factory.cooling", assembler.coolingRate()));
            if (assembler.alarm() > 0) lines.add(I18n.getString("mate.grid.alarm." + assembler.alarm()));
            else if (assembler.blockedPort() != 0) lines.add(I18n.getStringParams("mate.phase.full", assembler.blockedPort()));
            else if (assembler.turbine() && assembler.blocked()) lines.add(I18n.getString(
                    assembler.turbineMode() == 2 ? "mate.grid.turbine.wait" : "mate.grid.turbine.full"));
            else if (assembler.blocked()) lines.add(I18n.getString("mate.gui.blocked_output"));
            else if (assembler.isInsufficientEnergy()) lines.add(I18n.getString("mate.gui.insufficient_energy"));
            else if (assembler.startupSeconds() > 0) {
                lines.add(I18n.getStringParams("mate.phase.starting", assembler.startupSeconds()));
            }
            else if (assembler.isRunning()) lines.add(I18n.getStringParams("mate.gui.progress",
                    assembler.progress() * 100 / assembler.progressTotal()));
            else lines.add(I18n.getString("mate.gui.idle"));
            if (!assembler.targets().isBlank()) lines.add(I18n.getStringParams("mate.phase.target", assembler.targets()));
            lines.add(I18n.getStringParams("mate.phase.rate", assembler.inputRate(), assembler.activeEnergyPerTick()));
            if (assembler.modeKey() != null) {
                lines.add(I18n.getString(assembler.modeKey()));
                lines.add(I18n.getString("mate.phase.switch"));
            }
            drawHoverTooltip(lines, mouseX, mouseY);
            return;
        }
        if (!assembler.induction() && isMouseInLocalRect(28, 20, 13, 52, mouseX, mouseY)) {
            MATEFluid fluid = assembler.fluid();
            if (fluid == null || assembler.fluidAmount() <= 0) {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.fluid_empty", assembler.fluidCapacity())),
                        mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.fluid",
                        I18n.getString(fluid.translationKey()),
                        assembler.fluidAmount(),
                        assembler.fluidCapacity())), mouseX, mouseY);
            }
            return;
        }
        if (isMouseInLocalRect(155, 20, 13, 52, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.energy",
                    assembler.energy(), assembler.energyCapacity())), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(105, 40, 22, 12, mouseX, mouseY)) {
            if (assembler.blocked()) {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.blocked_output")), mouseX, mouseY);
            } else if (assembler.isInsufficientEnergy()) {
                drawHoverTooltip(List.of(
                        I18n.getString("mate.gui.insufficient_energy"),
                        I18n.getStringParams("mate.gui.energy_rate", assembler.activeEnergyPerTick())
                ), mouseX, mouseY);
            } else if (assembler.induction() && assembler.heat() < assembler.minimumHeat()) {
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.preheat", assembler.minimumHeat())), mouseX, mouseY);
            } else if (assembler.progress() > 0 && assembler.progressTotal() > 0) {
                int pct = Math.min(100, assembler.progress() * 100 / assembler.progressTotal());
                drawHoverTooltip(List.of(
                        I18n.getStringParams("mate.gui.progress", pct),
                        I18n.getStringParams("mate.gui.energy_rate", assembler.activeEnergyPerTick())
                ), mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
            return;
        }
        if (assembler.induction()) return;
        if (isMouseInLocalRect(8, 20, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.insert_fluid_bucket")), mouseX, mouseY);
            return;
        }
        if (isMouseInLocalRect(8, 56, 16, 16, mouseX, mouseY)) {
            drawHoverTooltip(List.of(I18n.getString("mate.gui.fluid_container_output")), mouseX, mouseY);
        }
    }

    private static final int ROWS = 7;
    private boolean picking;
    private int page;

    private int pages() { return Math.max(1, (assembler.programs().size() + ROWS - 1) / ROWS); }

    private static String product(AssemblerRecipe r) {
        if (r.output() != null) return r.output().getDisplayName();
        if (!r.fluids().isEmpty()) return I18n.getString(r.fluids().get(0).fluid().translationKey());
        return r.id().startsWith("flare_") ? I18n.getString("mate.factory.vent") : r.generatedEnergy() + " RE";
    }

    private static String ingredient(AssemblerRecipe r) {
        if (r.itemInputs().isEmpty()) return r.fluidInput() == null ? "-" : I18n.getString(r.fluidInput().translationKey());
        var first = r.itemInputs().get(0);
        return new ItemStack(first.item(), 1, Math.max(first.subtype(), 0)).getDisplayName();
    }

    private static List<String> describe(AssemblerRecipe r) {
        var lines = new java.util.ArrayList<String>();
        lines.add(I18n.getString("mate.feed.input"));
        for (var i : r.itemInputs()) lines.add(new ItemStack(i.item(), 1, Math.max(0, i.subtype())).getDisplayName() + " x" + i.count());
        if (r.fluidInput() != null) lines.add(I18n.getString(r.fluidInput().translationKey()) + " " + r.fluidAmount() + " mB");
        if (r.secondary() != null) lines.add(I18n.getString("mate.feed.second") +
                I18n.getString(r.secondary().fluid().translationKey()) + " " + r.secondary().amount() + " mB");
        if (r.sourceBelow() != null) lines.add(I18n.getString("mate.feed.source"));
        lines.add(I18n.getString("mate.feed.output"));
        for (var i : r.products()) lines.add(i.getDisplayName() + " x" + i.stackSize);
        for (var f : r.fluids()) lines.add(I18n.getString(f.fluid().translationKey()) + " " + f.amount() + " mB");
        if (r.id().startsWith("flare_")) lines.add(I18n.getString("mate.factory.vent"));
        if (r.generatedEnergy() > 0) lines.add(r.generatedEnergy() + " RE");
        return lines;
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        if (!picking) {
            super.drawScreen(mx, my, partial);
            return;
        }
        drawDefaultBackground();
        GuiRenderer.drawPanel(mc, guiLeft, guiTop, xSize, ySize);
        menuButton(8, 6, 48, 15, I18n.getString("mate.feed.auto"), assembler.program() == 0, mx, my);
        for (int i = 0; i < 3; i++) {
            int stock = 1 << (i * 2);
            menuButton(59 + i * 27, 6, 25, 15, stock + "x", stock == assembler.batches(), mx, my);
        }
        menuButton(145, 6, 23, 15, "X", false, mx, my);
        List<String> hint = isMouseInLocalRect(59, 6, 80, 15, mx, my) ? List.of(I18n.getString("mate.feed.stock")) : null;
        for (int i = 0; i < ROWS; i++) {
            int index = page * ROWS + i;
            if (index >= assembler.programs().size()) break;
            var recipe = assembler.programs().get(index);
            int y = 25 + i * 18;
            boolean selected = index + 1 == assembler.program();
            boolean over = isMouseInLocalRect(8, y, 160, 16, mx, my);
            GuiRenderer.drawButton(mc, guiLeft + 8, guiTop + y, 160, 16, over, selected);
            guiFont.drawString(fitLabel(ingredient(recipe), 67), guiLeft + 12, guiTop + y + 4, GuiTheme.TEXT_MUTED);
            guiFont.drawString(">", guiLeft + 81, guiTop + y + 4, GuiTheme.TEXT_MUTED);
            guiFont.drawString(fitLabel(product(recipe), 73), guiLeft + 91, guiTop + y + 4,
                    selected ? 0x7CE4CF : GuiTheme.TEXT_PRIMARY);
            if (over) hint = describe(recipe);
        }
        menuButton(8, 154, 34, 15, "<", false, mx, my);
        menuButton(134, 154, 34, 15, ">", false, mx, my);
        String number = (page + 1) + " / " + pages();
        guiFont.drawString(number, guiLeft + 88 - guiFont.getStringWidth(number) / 2, guiTop + 158, GuiTheme.TEXT_PRIMARY);
        if (hint != null) drawHoverTooltip(hint, mx, my);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        if (picking) page = Math.floorMod(page - Integer.signum(Mouse.getEventDWheel()), pages());
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (!picking) {
            if (button == 0 && assembler.turbine() && isMouseInLocalRect(8, 78, 160, 15, mx, my)) {
                sendButton(AssemblerContainer.TURBINE);
                return;
            }
            if (button == 0 && isMouseInLocalRect(120, 4, 48, 14, mx, my) && mc.thePlayer.inventory.getItemStack() == null) {
                picking = true;
                page = Math.max(0, assembler.program() - 1) / ROWS;
                return;
            }
            super.mouseClicked(mx, my, button);
            return;
        }
        if (button != 0) return;
        if (isMouseInLocalRect(145, 6, 23, 15, mx, my)) picking = false;
        if (isMouseInLocalRect(8, 6, 48, 15, mx, my)) {
            sendButton(0);
            picking = false;
        }
        for (int i = 0; i < 3; i++)
            if (isMouseInLocalRect(59 + i * 27, 6, 25, 15, mx, my)) sendButton(AssemblerContainer.STOCK + i);
        for (int i = 0; i < ROWS; i++) {
            int id = page * ROWS + i + 1;
            if (id <= assembler.programs().size() && isMouseInLocalRect(8, 25 + i * 18, 160, 16, mx, my)) {
                sendButton(id);
                picking = false;
                return;
            }
        }
        if (isMouseInLocalRect(8, 154, 34, 15, mx, my)) page = Math.floorMod(page - 1, pages());
        if (isMouseInLocalRect(134, 154, 34, 15, mx, my)) page = (page + 1) % pages();
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (!picking) super.keyTyped(c, key);
        else if (key == 1) picking = false;
    }
}
