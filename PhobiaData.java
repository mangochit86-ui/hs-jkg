package com.phobiamod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Данные игроков: список фобий/болезней и таймер. Хранится в world/phobiamod.json. */
public final class PhobiaData {
    /** Как часто выпадает новая фобия/болезнь: 4 минуты = 4800 тиков. */
    public static final int ROLL_TICKS = 4 * 60 * 20;
    /** Максимум одновременных фобий/болезней. Самая старая «проходит». */
    public static final int MAX_CONDITIONS = 12;

    public static class Entry {
        public List<String> active = new ArrayList<>();
        public int ticksLeft = ROLL_TICKS;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, Entry> map = new HashMap<>();

    private PhobiaData() {}

    private static Path file(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT).resolve("phobiamod.json");
    }

    public static Entry get(ServerPlayerEntity p) {
        return map.computeIfAbsent(p.getUuidAsString(), k -> new Entry());
    }

    public static void load(MinecraftServer server) {
        map = new HashMap<>();
        Path f = file(server);
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            Map<String, Entry> loaded = GSON.fromJson(r, new TypeToken<Map<String, Entry>>() {}.getType());
            if (loaded != null) {
                map = loaded;
                for (Entry e : map.values()) {
                    if (e.active == null) e.active = new ArrayList<>();
                    e.active.removeIf(id -> !Conditions.BY_ID.containsKey(id));
                }
            }
        } catch (Exception ex) {
            PhobiaMod.LOGGER.warn("Не удалось прочитать phobiamod.json", ex);
        }
    }

    public static void save(MinecraftServer server) {
        try (Writer w = Files.newBufferedWriter(file(server), StandardCharsets.UTF_8)) {
            GSON.toJson(map, w);
        } catch (Exception ex) {
            PhobiaMod.LOGGER.warn("Не удалось сохранить phobiamod.json", ex);
        }
    }
}
