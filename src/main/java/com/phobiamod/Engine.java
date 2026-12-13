package com.phobiamod;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Серверная логика: таймер, выпадение фобий, применение эффектов. */
public final class Engine {
    private static final Random R = new Random();

    private Engine() {}

    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive()) continue;
            PhobiaData.Entry d = PhobiaData.get(p);

            if (--d.ticksLeft <= 0) {
                d.ticksLeft = PhobiaData.ROLL_TICKS;
                roll(p, d);
            }

            boolean affected = !p.isCreative() && !p.isSpectator();
            boolean second = p.age % 20 == 0;
            if (affected) {
                for (String id : new ArrayList<>(d.active)) {
                    Condition c = Conditions.BY_ID.get(id);
                    if (c == null) continue;
                    try {
                        c.perTick.accept(p);
                        if (second) c.perSecond.accept(p);
                    } catch (RuntimeException ex) {
                        PhobiaMod.LOGGER.warn("Ошибка в эффекте " + id, ex);
                    }
                }
            }
            if (second) sync(p, d);
        }
    }

    public static void roll(ServerPlayerEntity p, PhobiaData.Entry d) {
        List<Condition> pool = new ArrayList<>();
        int total = 0;
        for (Condition c : Conditions.ALL) {
            if (!d.active.contains(c.id)) {
                pool.add(c);
                total += c.weight;
            }
        }
        if (pool.isEmpty()) return;

        int r = R.nextInt(total);
        Condition picked = pool.get(pool.size() - 1);
        for (Condition c : pool) {
            r -= c.weight;
            if (r < 0) {
                picked = c;
                break;
            }
        }
        give(p, d, picked);
    }

    public static void give(ServerPlayerEntity p, PhobiaData.Entry d, Condition c) {
        if (d.active.contains(c.id)) return;
        d.active.add(c.id);
        while (d.active.size() > PhobiaData.MAX_CONDITIONS) {
            String old = d.active.remove(0);
            Condition oc = Conditions.BY_ID.get(old);
            if (oc != null) {
                p.sendMessage(Text.literal("§aВас отпустило: " + oc.name), false);
            }
        }
        String kind = c.kind == Condition.Kind.PHOBIA ? "фобия" : "болезнь";
        p.sendMessage(Text.literal("§c[!] Вам выпала " + kind + ": §l" + c.name + "§r§7 - " + c.description
                + " §8(/что " + c.name.toLowerCase() + ")"), false);
        p.playSoundToPlayer(SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 1f, 1f);
        PhobiaData.save(p.server);
        sync(p, d);
    }

    public static void sync(ServerPlayerEntity p) {
        sync(p, PhobiaData.get(p));
    }

    public static void sync(ServerPlayerEntity p, PhobiaData.Entry d) {
        ServerPlayNetworking.send(p, new SyncPayload(d.ticksLeft, new ArrayList<>(d.active)));
    }

    public static boolean has(ServerPlayerEntity p, String id) {
        return PhobiaData.get(p).active.contains(id);
    }

    public static boolean blocksChat(ServerPlayerEntity p) {
        for (String id : PhobiaData.get(p).active) {
            Condition c = Conditions.BY_ID.get(id);
            if (c != null && c.blocksChat) return true;
        }
        return false;
    }
}
