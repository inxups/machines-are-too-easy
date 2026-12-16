package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loaded only for standalone Apple Silicon windows that requested High DPI. */
final class MacRetina {
    private static final boolean LOADED = load();

    private MacRetina() {}

    private static native boolean enableSurface();

    static boolean enable() {
        try {
            return LOADED && enableSurface();
        } catch (LinkageError error) {
            MachinesAreTooEasy.LOGGER.warn("Retina helper unavailable", error);
            return false;
        }
    }

    private static boolean load() {
        try (InputStream input = MacRetina.class.getResourceAsStream("/native/macos-arm64/libmate_retina.dylib")) {
            if (input == null) throw new IOException("Missing macOS Retina helper");
            Path library = Files.createTempFile("mate-retina-", ".dylib");
            try {
                try (var output = Files.newOutputStream(library)) {
                    input.transferTo(output);
                }
                System.load(library.toString());
                return true;
            } finally {
                library.toFile().deleteOnExit();
            }
        } catch (IOException | SecurityException | LinkageError error) {
            MachinesAreTooEasy.LOGGER.warn("Could not load macOS Retina helper", error);
            return false;
        }
    }
}
