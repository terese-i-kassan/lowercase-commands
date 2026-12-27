package com.example.lowercasecommands;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

public class LowercaseConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lowercasecommands.json");
    private static LowercaseConfig instance = new LowercaseConfig();

    public boolean enabled = true;

    public static LowercaseConfig get() {
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                LowercaseConfig loaded = GSON.fromJson(Files.readString(FILE), LowercaseConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[lowercasecommands] Could not read config, using defaults: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[lowercasecommands] Could not save config: " + e);
        }
    }
}
