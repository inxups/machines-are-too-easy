package com.pixulse.machines.client;

import com.google.gson.JsonObject;
import com.pixulse.machines.MachinesAreTooEasy;
import net.xiaoyu233.fml.FishModLoader;
import net.xiaoyu233.fml.config.Config;
import net.xiaoyu233.fml.config.ConfigEntry;
import net.xiaoyu233.fml.config.ConfigRegistry;
import net.xiaoyu233.fml.config.ConfigRoot;
import net.xiaoyu233.fml.util.FieldReference;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class MATEClientConfig {
    public static final String FILE_NAME = MachinesAreTooEasy.NAMESPACE + ".json";
    private static final int CONFIG_VERSION = 1;

    public static final FieldReference<Boolean> SHOW_JOIN_HINT = new FieldReference<>(true);

    public static final ConfigRoot ROOT = ConfigRoot.create(CONFIG_VERSION)
            .addEntry(ConfigEntry.of("ShowJoinHint", SHOW_JOIN_HINT)
                    .withComment("进入游戏时显示 QQ 群交流提示"));

    public static final ConfigRegistry INSTANCE = new ConfigRegistry(ROOT, new File(FILE_NAME));

    private static boolean initialized;

    private MATEClientConfig() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FishModLoader.addConfigRegistry(INSTANCE);
        INSTANCE.reloadConfig();
    }

    public static boolean shouldShowJoinHint() {
        init();
        return Boolean.TRUE.equals(SHOW_JOIN_HINT.get());
    }

    public static void setShowJoinHint(boolean enabled) {
        init();
        SHOW_JOIN_HINT.set(enabled);
        save();
    }

    public static synchronized void save() {
        File file = INSTANCE.getPathToConfigFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            MachinesAreTooEasy.LOGGER.warn("Failed to create config directory: {}", parent);
            return;
        }
        JsonObject root = ROOT.write();
        root.addProperty("config_version", CONFIG_VERSION);
        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8)) {
            Config.GSON.toJson(root, writer);
        } catch (IOException e) {
            MachinesAreTooEasy.LOGGER.warn("Failed to save client config {}", file, e);
        }
    }
}
