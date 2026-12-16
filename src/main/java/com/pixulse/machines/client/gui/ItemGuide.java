package com.pixulse.machines.client.gui;

import com.pixulse.machines.MachinesAreTooEasy;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IScreenListener;
import moddedmite.rustedironcore.api.event.listener.ITooltipListener;
import moddedmite.rustedironcore.api.keybinding.KeybindingV1;
import net.minecraft.*;
import net.xiaoyu233.fml.api.INamespaced;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class ItemGuide implements ITooltipListener, IScreenListener {
    @FunctionalInterface
    public interface Hover { ItemStack at(int x, int y); }

    private static final long HOLD_NS = 500_000_000L;
    private static KeybindingV1 binding;
    private static Hover emi;
    private static GuiScreen owner;
    private static int itemId, subtype;
    private static long start;
    private static boolean released = true;
    private static GuidePage page;

    public static void register() {
        var guide = new ItemGuide();
        Handlers.Tooltip.register(guide);
        Handlers.Screen.register(guide);
        Handlers.Keybinding.register(event -> {
            binding = new KeybindingV1("key.mate.guide", Keyboard.KEY_G, KeybindingV1.Category.INVENTORY);
            event.register(binding);
        });
    }

    public static void setEmiHover(Hover hover) { emi = hover; }

    static boolean owns(Item item) {
        if (item == null) return false;
        Object target = item instanceof ItemBlock block ? block.getBlock() : item;
        return target instanceof INamespaced named && MachinesAreTooEasy.NAMESPACE.equals(named.getNamespace());
    }

    @Override
    public void onTooltipTail(ItemStack stack, List<String> lines, EntityPlayer player, boolean advanced, Slot slot) {
        if (binding != null && binding.keyCode != 0 && owns(stack.getItem())) {
            lines.add("§7" + I18n.getStringParams("mate.guide.hold", GameSettings.getKeyDisplayString(binding.keyCode)));
        }
    }

    @Override
    public void onClose(GuiScreen screen) {
        if (owner == screen) reset();
    }

    private static void reset() {
        if (page != null) page.close();
        page = null;
        owner = null;
    }

    private static boolean down() {
        int key = binding == null ? 0 : binding.keyCode;
        if (key < 0) return key >= -100 && key + 100 < Mouse.getButtonCount() && Mouse.isButtonDown(key + 100);
        return key > 0 && key < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(key);
    }

    public static boolean consumeInput(GuiScreen screen) {
        if (page == null || owner != screen) return false;
        boolean close = false;
        while (Mouse.next()) {
            if (Mouse.getEventButtonState()) close = true;
            page.scroll(-Integer.signum(Mouse.getEventDWheel()));
        }
        while (Keyboard.next()) {
            if (!Keyboard.getEventKeyState()) continue;
            int k = Keyboard.getEventKey();
            if (k == Keyboard.KEY_ESCAPE || (k == binding.keyCode && !Keyboard.isRepeatEvent())) close = true;
            if (k == Keyboard.KEY_DOWN) page.scroll(1);
            if (k == Keyboard.KEY_UP) page.scroll(-1);
        }
        if (close) reset();
        return true;
    }

    private static ItemStack hovered(GuiScreen screen, int x, int y) {
        if (screen instanceof StockGui stock) {
            ItemStack icon = stock.guideStack(x, y);
            if (icon != null) return icon;
        }
        if (screen instanceof GuiContainer container) {
            Slot slot = container.getSlotThatMouseIsOver(x, y);
            if (slot != null) return slot.getStack();
        }
        return emi == null ? null : emi.at(x, y);
    }

    public static void draw() {
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = mc.currentScreen;
        if (owner != null && owner != screen) reset();
        if (screen == null || mc.thePlayer == null) return;
        boolean held = down();
        if (!held) released = true;
        if (page != null) {
            page.draw(mc, screen);
            return;
        }
        if (!held || !released || mc.thePlayer.inventory.getItemStack() != null) {
            owner = null;
            return;
        }
        int x = Mouse.getX() * screen.width / mc.displayWidth;
        int y = screen.height - Mouse.getY() * screen.height / mc.displayHeight - 1;
        update(screen, hovered(screen, x, y), x, y, System.nanoTime());
    }

    static void update(GuiScreen screen, ItemStack stack, int x, int y, long now) {
        if (stack == null || !owns(stack.getItem())) {
            owner = null;
            return;
        }
        if (owner != screen || stack.itemID != itemId || stack.getItemSubtype() != subtype) {
            owner = screen;
            itemId = stack.itemID;
            subtype = stack.getItemSubtype();
            start = now;
        }
        long elapsed = now - start;
        if (elapsed >= HOLD_NS) {
            page = new GuidePage(stack);
            released = false;
            return;
        }
        int left = Math.max(2, Math.min(screen.width - 44, x - 21));
        int top = y > screen.height - 18 ? y - 10 : y + 10;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        MateGuiRenderer.drawRoundedRect(left, top, 42, 4, 2, 0xEE15191C);
        MateGuiRenderer.drawRoundedRect(left + 1, top + 1, 40f * elapsed / HOLD_NS, 2, 1, 0xFF67CCB8);
        GL11.glPopAttrib();
    }
}
