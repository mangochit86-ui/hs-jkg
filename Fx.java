package com.phobiamod;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/** Вспомогательные методы для эффектов. */
public final class Fx {
    public static final Random R = new Random();

    private Fx() {}

    /** true примерно раз в n вызовов (вызовы идут раз в секунду). */
    public static boolean oneIn(int n) {
        return R.nextInt(n) == 0;
    }

    public static void eff(ServerPlayerEntity p, RegistryEntry<StatusEffect> e, int amp, int ticks) {
        p.addStatusEffect(new StatusEffectInstance(e, ticks, amp, false, false, true));
    }

    /** Сообщение над хотбаром. */
    public static void msg(ServerPlayerEntity p, String s) {
        p.sendMessage(Text.literal(s), true);
    }

    public static void sound(ServerPlayerEntity p, SoundEvent s, float vol, float pitch) {
        p.playSoundToPlayer(s, SoundCategory.PLAYERS, vol, pitch);
    }

    public static void hurt(ServerPlayerEntity p, float amount) {
        ServerWorld w = p.getServerWorld();
        p.damage(w, w.getDamageSources().magic(), amount);
    }

    public static boolean nearType(ServerPlayerEntity p, double r, EntityType<?>... types) {
        Set<EntityType<?>> set = new HashSet<>(Arrays.asList(types));
        return !p.getServerWorld()
                .getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(r), e -> e != p && set.contains(e.getType()))
                .isEmpty();
    }

    public static boolean otherPlayersNear(ServerPlayerEntity p, double r) {
        return !p.getServerWorld()
                .getEntitiesByClass(PlayerEntity.class, p.getBoundingBox().expand(r), e -> e != p)
                .isEmpty();
    }

    public static int countBlocks(ServerPlayerEntity p, int r, Predicate<BlockState> test) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = p.getBlockPos();
        int n = 0;
        for (BlockPos pos : BlockPos.iterate(c.add(-r, -r, -r), c.add(r, r, r))) {
            if (test.test(w.getBlockState(pos))) n++;
        }
        return n;
    }

    /** Сколько непустых блоков в кубе вокруг головы игрока (для клаустрофобии/агорафобии). */
    public static int solidAround(ServerPlayerEntity p, int r) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = BlockPos.ofFloored(p.getEyePos());
        int n = 0;
        for (BlockPos pos : BlockPos.iterate(c.add(-r, -r, -r), c.add(r, r, r))) {
            if (!w.getBlockState(pos).isAir()) n++;
        }
        return n;
    }

    /** Максимальная глубина пустоты под игроком и вокруг него (в радиусе 2 блока) - для акрофобии. */
    public static int maxDrop(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        BlockPos b = p.getBlockPos();
        int best = 0;
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                BlockPos.Mutable m = new BlockPos.Mutable(b.getX() + dx, b.getY(), b.getZ() + dz);
                int n = 0;
                for (int i = 0; i < 12; i++) {
                    m.move(0, -1, 0);
                    if (!w.getBlockState(m).isAir()) break;
                    n++;
                }
                best = Math.max(best, n);
            }
        }
        return best;
    }

    /** Сколько блоков воды подряд под игроком (до 6). */
    public static int waterBelow(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        BlockPos.Mutable m = p.getBlockPos().mutableCopy();
        int n = 0;
        for (int i = 0; i < 6; i++) {
            if (!w.getFluidState(m).isIn(FluidTags.WATER)) break;
            n++;
            m.move(0, -1, 0);
        }
        return n;
    }

    /** Меняет местами два случайных предмета в инвентаре (деменция). */
    public static void shuffleInventory(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        int a = R.nextInt(36);
        int b = R.nextInt(36);
        if (a == b) return;
        ItemStack x = inv.getStack(a);
        ItemStack y = inv.getStack(b);
        inv.setStack(a, y);
        inv.setStack(b, x);
    }

    /** Случайно переключает слот хотбара. */
    public static void randomHotbarSlot(ServerPlayerEntity p) {
        int s = R.nextInt(9);
        p.getInventory().selectedSlot = s;
        p.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(s));
    }

    /** Толкает игрока в случайную сторону (лунатизм). */
    public static void randomPush(ServerPlayerEntity p, double power) {
        double a = R.nextDouble() * Math.PI * 2;
        p.addVelocity(Math.cos(a) * power, 0.1, Math.sin(a) * power);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }
}
