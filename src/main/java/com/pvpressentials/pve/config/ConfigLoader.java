package com.pvpressentials.pve.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file;
    private static ModConfig config;

    private ConfigLoader() {
    }

    public static void init() {
        file = FabricLoader.getInstance().getConfigDir().resolve("pvp-essentials.json");
        load();
    }

    public static ModConfig get() {
        if (config == null) {
            config = new ModConfig();
        }
        return config;
    }

    public static void load() {
        if (file != null && Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                config = GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                e.printStackTrace();
                try {
                    Path bad = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
                    Files.move(file, bad);
                } catch (IOException ignored) {
                }
                config = null;
            }
        }
        if (config == null) {
            config = new ModConfig();
        }
        if (config.modules == null) {
            config.modules = new ModConfig.Modules();
        }
        if (config.stats == null) {
            config.stats = new ModConfig.Stats();
        }
        if (config.opponents == null) {
            config.opponents = new java.util.HashMap<>();
        }
    }

    public static void save() {
        if (file == null || config == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp)) {
                synchronized (config.opponents) {
                    GSON.toJson(config, writer);
                }
            }
            try {
                Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}