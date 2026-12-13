package com.phobiamod;

import java.util.List;

/** Данные, которые клиент получил от сервера. */
public final class ClientState {
    public static volatile boolean synced = false;
    public static volatile int ticksLeft = 0;
    public static volatile List<String> ids = List.of();

    private ClientState() {}

    public static boolean has(String id) {
        return ids.contains(id);
    }

    public static void reset() {
        synced = false;
        ticksLeft = 0;
        ids = List.of();
    }
}
