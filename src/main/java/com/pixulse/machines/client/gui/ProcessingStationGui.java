package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.gui.CoreContainerGui;
import com.inxups.inxvscore.client.gui.GuiRenderer;
import com.inxups.inxvscore.client.gui.GuiTheme;
import com.pixulse.machines.machine.processingstation.ProcessingStationContainer;
import com.pixulse.machines.machine.processingstation.ProcessingStationTile;
import com.pixulse.machines.recipe.ProcessingRecipe;
import net.minecraft.EntityPlayer;
import net.minecraft.I18n;
import net.minecraft.ItemStack;
import net.minecraft.RenderHelper;
import net.minecraft.Slot;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.List;
import java.util.Locale;

public final class ProcessingStationGui extends CoreContainerGui {
    private static final int BOX_X = 41;
    private static final int BOX_Y = 26;
    private static final int BOX_W = 64;
    private static final int BOX_H = 44;

    private static final int COLS = 3;
    private static final int ROWS = 2;
    private static final int BTN_START_X = 44;
    private static final int BTN_START_Y = 29;
    private static final int BTN_SIZE = 18;
    private static final int BTN_STEP = 20;

    private static final int ARROW_X = 111;
    private static final int ARROW_Y = 42;
    private static final int ARROW_W = 22;
    private static final int ARROW_H = 12;

    private final ProcessingStationTile tile;
    private final ProcessingStationContainer container;
    private int scrollRow;

    public ProcessingStationGui(EntityPlayer player, ProcessingStationTile tile) {
        super(new ProcessingStationContainer(player, tile), 176, 176);
        this.tile = tile;
        this.container = (ProcessingStationContainer) this.inventorySlots;
    }

    @Override
    protected String getGuiTitle() {
        return tile.hasCustomName()
                ? tile.getCustomNameOrUnlocalized()
                : I18n.getString(tile.getCustomNameOrUnlocalized());
    }

    @Override
    protected SlotStyle getSlotStyle(Slot slot) {
        if (slot.slotNumber == ProcessingStationTile.SLOT_OUTPUT) {
            return SlotStyle.OUTPUT;
        }
        return SlotStyle.NORMAL;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            List<ProcessingRecipe> recipes = container.getAvailableRecipes();
            int maxScroll = maxScrollRow(recipes.size());
            if (maxScroll > 0) {
                if (wheel > 0) {
                    scrollRow = Math.max(0, scrollRow - 1);
                } else {
                    scrollRow = Math.min(maxScroll, scrollRow + 1);
                }
            }
        }
    }

    @Override
    protected void drawMachineBackground(float partialTicks, int mouseX, int mouseY) {
        GuiRenderer.drawRoundedRect(guiLeft + BOX_X, guiTop + BOX_Y, BOX_W, BOX_H,
                GuiTheme.SLOT_RADIUS, GuiTheme.SLOT_BG);
        GuiRenderer.drawRoundedRectOutline(guiLeft + BOX_X, guiTop + BOX_Y, BOX_W, BOX_H,
                GuiTheme.SLOT_RADIUS, GuiRenderer.getHairline(mc), GuiTheme.SLOT_BORDER);

        List<ProcessingRecipe> recipes = container.getAvailableRecipes();
        clampScrollRow(recipes.size());
        int startIndex = scrollRow * COLS;
        int visibleSlots = COLS * ROWS;

        for (int slotIdx = 0; slotIdx < visibleSlots; slotIdx++) {
            int recipeIdx = startIndex + slotIdx;
            if (recipeIdx >= recipes.size()) {
                break;
            }
            int col = slotIdx % COLS;
            int row = slotIdx / COLS;
            int bx = BTN_START_X + col * BTN_STEP;
            int by = BTN_START_Y + row * BTN_STEP;
            boolean hovered = isMouseInLocalRect(bx, by, BTN_SIZE, BTN_SIZE, mouseX, mouseY);
            boolean selected = recipeIdx == container.selectedRecipeIndex;

            GuiRenderer.drawButton(mc, guiLeft + bx, guiTop + by, BTN_SIZE, BTN_SIZE, hovered, selected);
            if (selected) {
                GuiRenderer.drawRoundedRectOutline(guiLeft + bx, guiTop + by, BTN_SIZE, BTN_SIZE,
                        GuiTheme.BUTTON_RADIUS, GuiRenderer.getHairline(mc), GuiTheme.FLAME_FILL);
            }
        }

        float ratio = container.craftTimeTotal > 0 ? container.craftTime / (float) container.craftTimeTotal : 0.0F;
        GuiRenderer.drawProgressArrow(mc, guiLeft + ARROW_X, guiTop + ARROW_Y, ARROW_W, ARROW_H, ratio);
    }

    @Override
    protected void drawMachineForeground(int mouseX, int mouseY) {
        List<ProcessingRecipe> recipes = container.getAvailableRecipes();
        clampScrollRow(recipes.size());

        if (recipes.isEmpty()) {
            String hint = I18n.getString("mate.gui.insert_ingot");
            int textWidth = guiFont.getStringWidth(hint);
            if (textWidth <= BOX_W - 4) {
                guiFont.drawString(hint, BOX_X + (BOX_W - textWidth) / 2, BOX_Y + (BOX_H - 8) / 2,
                        GuiTheme.TEXT_MUTED);
            }
            return;
        }

        int startIndex = scrollRow * COLS;
        int visibleSlots = COLS * ROWS;

        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        itemRenderer.zLevel = 100.0F;

        for (int slotIdx = 0; slotIdx < visibleSlots; slotIdx++) {
            int recipeIdx = startIndex + slotIdx;
            if (recipeIdx >= recipes.size()) {
                break;
            }
            int col = slotIdx % COLS;
            int row = slotIdx / COLS;
            int ix = BTN_START_X + col * BTN_STEP + 1;
            int iy = BTN_START_Y + row * BTN_STEP + 1;
            ItemStack output = recipes.get(recipeIdx).outputCopy();
            itemRenderer.renderItemAndEffectIntoGUI(fontRenderer, mc.getTextureManager(), output, ix, iy);
            itemRenderer.renderItemOverlayIntoGUI(fontRenderer, mc.getTextureManager(), output, ix, iy);
        }

        itemRenderer.zLevel = 0.0F;
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0) {
            int recipeIdx = recipeIndexAt(mouseX, mouseY);
            if (recipeIdx >= 0) {
                mc.playerController.sendEnchantPacket(inventorySlots.windowId, recipeIdx);
                mc.sndManager.playSoundFX("random.click", 1.0F, 1.0F);
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void drawOverlayTooltips(int mouseX, int mouseY) {
        List<ProcessingRecipe> recipes = container.getAvailableRecipes();
        int recipeIdx = recipeIndexAt(mouseX, mouseY, recipes);
        if (recipeIdx >= 0) {
            ProcessingRecipe recipe = recipes.get(recipeIdx);
            ItemStack output = recipe.outputCopy();
            String title = output.getDisplayName() + (output.stackSize > 1 ? " x" + output.stackSize : "");
            String seconds = String.format(Locale.ROOT, "%.1f", recipe.durationTicks() / 20.0F);
            String durationLine = I18n.getStringParams("mate.gui.process_time", seconds);
            String actionLine = I18n.getString(recipeIdx == container.selectedRecipeIndex
                    ? "mate.gui.processing_cancel"
                    : "mate.gui.click_to_process");
            drawHoverTooltip(List.of(title, durationLine, actionLine), mouseX, mouseY);
            return;
        }

        if (isMouseInLocalRect(ARROW_X - 2, ARROW_Y - 2, ARROW_W + 4, ARROW_H + 4, mouseX, mouseY)) {
            if (container.craftTime > 0 && container.craftTimeTotal > 0) {
                int pct = Math.min(100, container.craftTime * 100 / container.craftTimeTotal);
                drawHoverTooltip(List.of(I18n.getStringParams("mate.gui.progress", pct)), mouseX, mouseY);
            } else if (container.selectedRecipeIndex >= 0 && container.selectedRecipeIndex < recipes.size()
                    && !container.canAcceptOutput(recipes.get(container.selectedRecipeIndex))) {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.output_full")), mouseX, mouseY);
            } else {
                drawHoverTooltip(List.of(I18n.getString("mate.gui.idle")), mouseX, mouseY);
            }
        }
    }

    private int recipeIndexAt(int mouseX, int mouseY) {
        return recipeIndexAt(mouseX, mouseY, container.getAvailableRecipes());
    }

    private int recipeIndexAt(int mouseX, int mouseY, List<ProcessingRecipe> recipes) {
        clampScrollRow(recipes.size());
        int startIndex = scrollRow * COLS;
        int visibleSlots = COLS * ROWS;
        for (int slotIdx = 0; slotIdx < visibleSlots; slotIdx++) {
            int recipeIdx = startIndex + slotIdx;
            if (recipeIdx >= recipes.size()) {
                break;
            }
            int col = slotIdx % COLS;
            int row = slotIdx / COLS;
            int bx = BTN_START_X + col * BTN_STEP;
            int by = BTN_START_Y + row * BTN_STEP;
            if (isMouseInLocalRect(bx, by, BTN_SIZE, BTN_SIZE, mouseX, mouseY)) {
                return recipeIdx;
            }
        }
        return -1;
    }

    private int maxScrollRow(int totalRecipes) {
        int totalRows = (totalRecipes + COLS - 1) / COLS;
        return Math.max(0, totalRows - ROWS);
    }

    private void clampScrollRow(int totalRecipes) {
        int max = maxScrollRow(totalRecipes);
        if (scrollRow > max) {
            scrollRow = max;
        }
        if (scrollRow < 0) {
            scrollRow = 0;
        }
    }
}
