package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import org.lwjgl.opengl.Display;

import java.awt.GraphicsEnvironment;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Display and mouse coordinates stay logical. Only operations on the drawable use pixels. */
public final class MateDisplay {
    private static final MethodHandle PIXEL_SCALE = findPixelScale();
    private static float scale = 1.0F;
    private static boolean pixelScaleAvailable;
    private static boolean logged;

    private MateDisplay() {}

    private static MethodHandle findPixelScale() {
        try {
            return MethodHandles.publicLookup().findStatic(Display.class, "getPixelScaleFactor",
                    MethodType.methodType(float.class));
        } catch (NoSuchMethodException | IllegalAccessException | SecurityException e) {
            return null; // Original 1.6.4 LWJGL 2.9.1
        }
    }

    public static void beforeWindow() {
        if (!Boolean.parseBoolean(System.getProperty("mate.hidpi", "true"))) return;
        String os = System.getProperty("os.name", "");
        if (os.startsWith("Mac") && PIXEL_SCALE != null) {
            System.getProperties().putIfAbsent("org.lwjgl.opengl.Display.enableHighDPI", "true");
        } else if (os.startsWith("Windows")) {
            // Have the JDK request DPI awareness before LWJGL creates its HWND. On Windows
            // the client rect and mouse are already in the same pixels as the drawable.
            System.getProperties().putIfAbsent("sun.java2d.dpiaware", "true");
            try {
                GraphicsEnvironment.getLocalGraphicsEnvironment();
            } catch (RuntimeException | LinkageError | java.awt.AWTError e) {
                MachinesAreTooEasy.LOGGER.warn("Could not initialize Windows display DPI awareness", e);
            }
        }
    }

    public static void refresh() {
        float next = 1.0F;
        boolean available = false;
        if (PIXEL_SCALE != null) {
            try {
                float value = (float) PIXEL_SCALE.invokeExact();
                if (Float.isFinite(value) && value >= 1.0F) {
                    available = true;
                    next = value;
                }
            } catch (Throwable e) {
                if (e instanceof Error error && !(error instanceof LinkageError)) throw error;
                if (!logged) MachinesAreTooEasy.LOGGER.warn("Cannot read LWJGL pixel scale", e);
            }
        }
        if (!logged || scale != next || pixelScaleAvailable != available) {
            pixelScaleAvailable = available;
            scale = next;
            logged = true;
            MachinesAreTooEasy.LOGGER.info("MATE drawable scale {}, window {}x{}, framebuffer {}x{}, GUI font {}", scale,
                    Display.getWidth(), Display.getHeight(), pixels(Display.getWidth()), pixels(Display.getHeight()),
                    available ? "bundled" : "Minecraft");
        }
    }

    // A valid 1x result is common on Windows. A missing or broken API also falls back
    // to 1x for the viewport, but must keep the original Minecraft font.
    public static boolean hasPixelScale() {
        return pixelScaleAvailable;
    }

    public static float scale() {
        return scale;
    }

    public static int pixels(int logical) {
        return Math.round(logical * scale);
    }
}
