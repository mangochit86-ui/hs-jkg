package com.phobiamod;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.function.Consumer;

/** Одна фобия или болезнь. */
public final class Condition {
    public enum Kind { PHOBIA, DISEASE }

    public final String id;
    public final String name;
    public final String description;
    public final Kind kind;
    /** Чем больше вес, тем чаще выпадает (популярность в реальной жизни). */
    public final int weight;
    /** Вызывается раз в секунду. */
    public final Consumer<ServerPlayerEntity> perSecond;
    /** Вызывается каждый тик (для быстрых реакций). */
    public Consumer<ServerPlayerEntity> perTick = p -> {};
    /** Если true, часть сообщений игрока в чате не отправляется. */
    public boolean blocksChat = false;

    private Condition(String id, String name, Kind kind, int weight, String description, Consumer<ServerPlayerEntity> perSecond) {
        this.id = id;
        this.name = name;
        this.kind = kind;
        this.weight = weight;
        this.description = description;
        this.perSecond = perSecond;
    }

    public static Condition phobia(String id, String name, int weight, String desc, Consumer<ServerPlayerEntity> sec) {
        return new Condition(id, name, Kind.PHOBIA, weight, desc, sec);
    }

    public static Condition disease(String id, String name, int weight, String desc, Consumer<ServerPlayerEntity> sec) {
        return new Condition(id, name, Kind.DISEASE, weight, desc, sec);
    }

    public Condition fast(Consumer<ServerPlayerEntity> f) {
        this.perTick = f;
        return this;
    }

    public Condition chat() {
        this.blocksChat = true;
        return this;
    }
}
