package ru.rootpoint.credits;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class ModStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE_PATH = FabricLoader.getInstance().getConfigDir().resolve("credits_storage.json");

    private static Data INSTANCE = new Data();

    public static class Data {
        public Set<Credit> credits = new HashSet<>();
        public Set<Pos> chests = new HashSet<>();
        public Set<Pos> pendingChests = new HashSet<>();
    }

    public static Data get() {
        return INSTANCE;
    }

    public static void load() {
        File file = FILE_PATH.toFile();
        if (!file.exists()) {
            save();
            return;
        }
        try (FileReader reader = new FileReader(file)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null) {
                INSTANCE = loaded;
                if (INSTANCE.credits == null) INSTANCE.credits = new HashSet<>();
                if (INSTANCE.chests == null) INSTANCE.chests = new HashSet<>();
                if (INSTANCE.pendingChests == null) INSTANCE.pendingChests = new HashSet<>();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(FILE_PATH.toFile())) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
