package com.phobiamod;

import static com.phobiamod.Condition.disease;
import static com.phobiamod.Condition.phobia;
import static com.phobiamod.Fx.*;
import static net.minecraft.entity.effect.StatusEffects.*;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Все фобии и болезни.
 * weight = популярность в жизни: чем больше число, тем чаще выпадает.
 */
public final class Conditions {
    public static final List<Condition> ALL = new ArrayList<>();
    public static final Map<String, Condition> BY_ID = new LinkedHashMap<>();

    private static final SoundEvent[] SCARY = {
            SoundEvents.ENTITY_CREEPER_PRIMED, SoundEvents.ENTITY_ENDERMAN_STARE, SoundEvents.ENTITY_ZOMBIE_AMBIENT,
            SoundEvents.ENTITY_SKELETON_AMBIENT, SoundEvents.ENTITY_SPIDER_AMBIENT, SoundEvents.ENTITY_PHANTOM_AMBIENT
    };

    private static final String[] HYPO = {
            "§7Кажется, у вас поднялась температура...", "§7Что-то колет в боку. Это серьёзно?",
            "§7Вам кажется, что вы тяжело больны.", "§7Горло першит. Наверное, это что-то страшное."
    };

    private Conditions() {}

    private static void add(Condition c) {
        ALL.add(c);
    }

    private static ServerWorld w(ServerPlayerEntity p) {
        return p.getServerWorld();
    }

    private static boolean night(ServerPlayerEntity p) {
        long t = w(p).getTimeOfDay() % 24000L;
        return t >= 13000L && t < 23000L;
    }

    private static boolean dark(ServerPlayerEntity p, int level) {
        return w(p).getLightLevel(p.getBlockPos()) <= level;
    }

    private static boolean sunny(ServerPlayerEntity p) {
        ServerWorld world = w(p);
        return world.isDay() && !world.isRaining() && world.isSkyVisible(p.getBlockPos());
    }

    private static boolean snowIce(BlockState s) {
        return s.isOf(Blocks.SNOW) || s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.POWDER_SNOW)
                || s.isOf(Blocks.ICE) || s.isOf(Blocks.PACKED_ICE) || s.isOf(Blocks.BLUE_ICE);
    }

    private static boolean fire(BlockState s) {
        return s.isOf(Blocks.FIRE) || s.isOf(Blocks.SOUL_FIRE) || s.isOf(Blocks.LAVA)
                || s.isOf(Blocks.CAMPFIRE) || s.isOf(Blocks.SOUL_CAMPFIRE);
    }

    public static Condition find(String query) {
        String q = norm(query);
        if (q.isEmpty()) return null;
        for (Condition c : ALL) {
            if (c.id.equals(q) || norm(c.name).equals(q)) return c;
        }
        for (Condition c : ALL) {
            if (norm(c.name).startsWith(q)) return c;
        }
        for (Condition c : ALL) {
            if (norm(c.name).contains(q)) return c;
        }
        return null;
    }

    private static String norm(String s) {
        return s.trim().toLowerCase().replace('ё', 'е');
    }

    public static List<String> names() {
        List<String> l = new ArrayList<>();
        for (Condition c : ALL) l.add(c.name.toLowerCase());
        return l;
    }

    public static List<String> ids() {
        return new ArrayList<>(BY_ID.keySet());
    }

    static {
        // ======================= ФОБИИ =======================
        add(phobia("arachno", "Арахнофобия", 30, "Боязнь пауков.", p -> {
            if (nearType(p, 10, EntityType.SPIDER, EntityType.CAVE_SPIDER)) {
                eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60); eff(p, NAUSEA, 0, 100);
            }
        }));
        add(phobia("acro", "Акрофобия", 28, "Боязнь высоты.", p -> {
            if (maxDrop(p) >= 8) {
                eff(p, NAUSEA, 0, 100); eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("claustro", "Клаустрофобия", 25, "Боязнь тесных замкнутых пространств.", p -> {
            if (solidAround(p, 2) >= 95) {
                eff(p, DARKNESS, 0, 80); eff(p, SLOWNESS, 0, 60); eff(p, NAUSEA, 0, 100);
            }
        }));
        add(phobia("socio", "Социофобия", 25, "Боязнь людей и общения.", p -> {
            if (otherPlayersNear(p, 10) || nearType(p, 5, EntityType.VILLAGER, EntityType.WANDERING_TRADER)) {
                eff(p, WEAKNESS, 1, 60); eff(p, MINING_FATIGUE, 1, 60); eff(p, NAUSEA, 0, 80);
            }
        }).chat());
        add(phobia("nycto", "Никтофобия", 22, "Боязнь темноты.", p -> {
            if (dark(p, 4)) {
                eff(p, DARKNESS, 0, 80); eff(p, WEAKNESS, 0, 60); eff(p, SLOWNESS, 0, 60);
                if (oneIn(10)) sound(p, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1f, 1f);
            }
        }));
        add(phobia("aqua", "Аквафобия", 18, "Боязнь воды. Нельзя пить воду, а плавать можно только в лодке.", p -> {
            if (p.isTouchingWater() && !(p.getVehicle() instanceof AbstractBoatEntity)) {
                hurt(p, 1.0f); eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 1, 60);
                msg(p, "§bВода! Вы паникуете!");
            }
        }));
        add(phobia("thanato", "Танатофобия", 20, "Боязнь смерти.", p -> {
            if (p.getHealth() <= 6f) {
                eff(p, NAUSEA, 0, 100); eff(p, SLOWNESS, 0, 60); eff(p, WEAKNESS, 0, 60);
                if (oneIn(5)) msg(p, "§4Вы боитесь умереть!");
            }
        }));
        add(phobia("pyro", "Пирофобия", 15, "Боязнь огня.", p -> {
            if (p.isOnFire() || countBlocks(p, 3, Conditions::fire) > 0) {
                eff(p, SLOWNESS, 1, 60); eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("hemo", "Гемофобия", 15, "Боязнь крови.", p -> {
            if (p.getHealth() <= 8f) {
                eff(p, DARKNESS, 0, 80); eff(p, NAUSEA, 0, 80);
            }
        }));
        add(phobia("necro", "Некрофобия", 15, "Боязнь мертвецов и всего, что связано со смертью.", p -> {
            if (nearType(p, 8, EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.SKELETON,
                    EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON,
                    EntityType.ZOMBIE_VILLAGER, EntityType.ZOMBIFIED_PIGLIN)) {
                eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("mizo", "Мизофобия", 15, "Боязнь грязи и микробов.", p -> {
            BlockState at = w(p).getBlockState(p.getBlockPos());
            BlockState below = w(p).getBlockState(p.getBlockPos().down());
            boolean mud = at.isOf(Blocks.MUD) || below.isOf(Blocks.MUD)
                    || below.isOf(Blocks.MUDDY_MANGROVE_ROOTS) || at.isOf(Blocks.MUDDY_MANGROVE_ROOTS);
            boolean dirty = p.getMainHandStack().isOf(Items.ROTTEN_FLESH) || p.getMainHandStack().isOf(Items.SPIDER_EYE);
            if (mud || dirty) {
                eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("cyno", "Кинофобия", 14, "Боязнь собак.", p -> {
            if (nearType(p, 8, EntityType.WOLF)) { eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60); }
        }));
        add(phobia("glosso", "Глоссофобия", 14, "Боязнь публичных выступлений: страшно писать в чат.", p -> {}).chat());
        add(phobia("api", "Апифобия", 12, "Боязнь пчёл и ос.", p -> {
            if (nearType(p, 8, EntityType.BEE)) { eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60); eff(p, NAUSEA, 0, 80); }
        }));
        add(phobia("bronto", "Бронтофобия", 12, "Боязнь грома и грозы.", p -> {
            if (w(p).isThundering()) { eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 1, 60); eff(p, NAUSEA, 0, 80); }
        }));
        add(phobia("mono", "Монофобия", 12, "Боязнь одиночества.", p -> {
            if (!otherPlayersNear(p, 24) && !nearType(p, 24, EntityType.VILLAGER, EntityType.IRON_GOLEM, EntityType.WANDERING_TRADER)) {
                eff(p, WEAKNESS, 0, 60);
                if (oneIn(40)) msg(p, "§7Вам одиноко и страшно...");
            }
        }));
        add(phobia("thalasso", "Талассофобия", 10, "Боязнь глубокой воды и моря.", p -> {
            boolean onWater = p.isTouchingWater() || p.getVehicle() instanceof AbstractBoatEntity;
            if (onWater && waterBelow(p) >= 4) {
                eff(p, DARKNESS, 0, 80); eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 1, 60);
            }
        }));
        add(phobia("aero", "Аэрофобия", 10, "Боязнь полётов.", p -> {
            if (p.isFallFlying()) {
                eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60);
                if (oneIn(3)) { hurt(p, 1f); msg(p, "§cВам плохо от полёта!"); }
            }
        }));
        add(phobia("agora", "Агорафобия", 10, "Боязнь открытых пространств.", p -> {
            if (w(p).isSkyVisible(p.getBlockPos()) && solidAround(p, 2) <= 32) {
                eff(p, SLOWNESS, 0, 60); eff(p, NAUSEA, 0, 80);
            }
        }));
        add(phobia("ichthyo", "Ихтиофобия", 9, "Боязнь рыб.", p -> {
            if (nearType(p, 8, EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, EntityType.PUFFERFISH)) {
                eff(p, WEAKNESS, 1, 60); eff(p, NAUSEA, 0, 80);
            }
        }));
        add(phobia("ailuro", "Айлурофобия", 8, "Боязнь кошек.", p -> {
            if (nearType(p, 8, EntityType.CAT, EntityType.OCELOT)) { eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60); }
        }));
        add(phobia("ornitho", "Орнитофобия", 8, "Боязнь птиц.", p -> {
            if (nearType(p, 8, EntityType.CHICKEN, EntityType.PARROT)) { eff(p, SLOWNESS, 1, 60); eff(p, NAUSEA, 0, 80); }
        }));
        add(phobia("equino", "Эквинофобия", 8, "Боязнь лошадей.", p -> {
            if (p.getVehicle() instanceof AbstractHorseEntity
                    || nearType(p, 8, EntityType.HORSE, EntityType.DONKEY, EntityType.MULE,
                    EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE)) {
                eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("trypano", "Трипанофобия", 8, "Боязнь уколов и игл.", p -> {
            if (countBlocks(p, 2, s -> s.isOf(Blocks.CACTUS) || s.isOf(Blocks.POINTED_DRIPSTONE)
                    || s.isOf(Blocks.SWEET_BERRY_BUSH)) > 0) {
                eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60); eff(p, SLOWNESS, 0, 60);
            }
        }));
        add(phobia("amax", "Амаксофобия", 8, "Боязнь езды на транспорте.", p -> {
            if (p.hasVehicle()) { eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 60); }
        }));
        add(phobia("batho", "Батофобия", 8, "Боязнь глубины и пропастей.", p -> {
            if (p.getBlockY() < 0) { eff(p, DARKNESS, 0, 80); eff(p, SLOWNESS, 0, 60); }
        }));
        add(phobia("phasmo", "Фасмофобия", 7, "Боязнь призраков.", p -> {
            if (nearType(p, 10, EntityType.VEX, EntityType.PHANTOM)) { eff(p, DARKNESS, 0, 80); eff(p, SLOWNESS, 1, 60); }
        }));
        add(phobia("dendro", "Дендрофобия", 7, "Боязнь деревьев и густого леса.", p -> {
            if (countBlocks(p, 3, s -> s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS)) >= 40) {
                eff(p, NAUSEA, 0, 100); eff(p, SLOWNESS, 0, 60);
            }
        }));
        add(phobia("zoo", "Зоофобия", 6, "Боязнь животных.", p -> {
            if (!w(p).getEntitiesByClass(AnimalEntity.class, p.getBoundingBox().expand(6), e -> true).isEmpty()) {
                eff(p, WEAKNESS, 0, 60); eff(p, SLOWNESS, 0, 60);
            }
        }));
        add(phobia("mega", "Мегалофобия", 6, "Боязнь огромных объектов.", p -> {
            if (nearType(p, 16, EntityType.IRON_GOLEM, EntityType.RAVAGER, EntityType.GHAST,
                    EntityType.ENDER_DRAGON, EntityType.WARDEN, EntityType.WITHER)) {
                eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60);
            }
        }));
        add(phobia("hiono", "Хионофобия", 6, "Боязнь снега и льда.", p -> {
            BlockState at = w(p).getBlockState(p.getBlockPos());
            BlockState below = w(p).getBlockState(p.getBlockPos().down());
            if (snowIce(at) || snowIce(below)) { eff(p, SLOWNESS, 1, 60); eff(p, WEAKNESS, 0, 60); }
        }));

        // ======================= БОЛЕЗНИ =======================
        add(disease("cold", "Простуда (ОРВИ)", 70, "Вирусная инфекция: насморк, кашель, слабость.", p -> {
            eff(p, WEAKNESS, 0, 60);
            if (oneIn(25)) {
                msg(p, "§7Апчхи!"); eff(p, SLOWNESS, 3, 40); sound(p, SoundEvents.ENTITY_PANDA_SNEEZE, 1f, 1f);
            }
        }));
        add(disease("flu", "Грипп", 55, "Тяжёлая вирусная инфекция: жар, ломота, слабость.", p -> {
            eff(p, WEAKNESS, 1, 60); eff(p, SLOWNESS, 0, 60); eff(p, HUNGER, 0, 60);
            if (oneIn(45)) { msg(p, "§cОзноб и жар..."); eff(p, NAUSEA, 0, 100); }
        }));
        add(disease("allergy", "Аллергия", 40, "Реакция организма на пыльцу, шерсть или пыль.", p -> {
            if (countBlocks(p, 3, s -> s.isIn(BlockTags.FLOWERS)) > 0) {
                eff(p, NAUSEA, 0, 80); eff(p, SLOWNESS, 1, 60);
                if (oneIn(6)) { msg(p, "§7Апчхи! Аллергия!"); sound(p, SoundEvents.ENTITY_PANDA_SNEEZE, 1f, 1.2f); }
            }
        }));
        add(disease("poisoning", "Отравление", 40, "Расстройство из-за испорченной еды.", p -> {
            eff(p, HUNGER, 1, 60);
            if (oneIn(25)) { msg(p, "§2Вас тошнит..."); eff(p, NAUSEA, 0, 160); eff(p, POISON, 0, 80); }
        }));
        add(disease("depress", "Депрессия", 35, "Упадок сил и апатия. Днём на солнце становится легче.", p -> {
            if (!sunny(p)) { eff(p, SLOWNESS, 0, 60); eff(p, MINING_FATIGUE, 0, 60); }
        }));
        add(disease("migraine", "Мигрень", 30, "Приступы сильной головной боли.", p -> {
            if (oneIn(60)) {
                msg(p, "§cМигрень! Голова раскалывается...");
                eff(p, NAUSEA, 0, 240); eff(p, DARKNESS, 0, 240); eff(p, WEAKNESS, 0, 240);
            }
        }));
        add(disease("insomnia", "Бессонница", 30, "Нарушение сна: вечная усталость.", p -> {
            eff(p, WEAKNESS, 0, 60); eff(p, MINING_FATIGUE, 0, 60);
            if (oneIn(40)) msg(p, "§7Глаза слипаются, но уснуть не получается...");
        }));
        add(disease("gastritis", "Гастрит", 30, "Воспаление слизистой желудка.", p -> {
            eff(p, HUNGER, 0, 60);
            if (p.getHungerManager().getFoodLevel() <= 6 && oneIn(8)) {
                msg(p, "§cЖелудок болит!"); eff(p, NAUSEA, 0, 100); eff(p, WEAKNESS, 0, 100);
            }
        }));
        add(disease("asthma", "Астма", 22, "Хроническая болезнь дыхательных путей: приступы удушья при нагрузке.", p -> {})
                .fast(p -> {
                    if (p.isSprinting() && R.nextInt(70) == 0) {
                        eff(p, SLOWNESS, 2, 160); eff(p, WEAKNESS, 1, 160);
                        p.setSprinting(false);
                        msg(p, "§cПриступ астмы! Нечем дышать!");
                        sound(p, SoundEvents.ENTITY_PLAYER_BREATH, 1f, 0.8f);
                    }
                }));
        add(disease("angina", "Ангина", 25, "Воспаление горла: боль и жар. Трудно говорить.", p -> {
            eff(p, WEAKNESS, 0, 60); eff(p, SLOWNESS, 0, 60);
        }).chat());
        add(disease("bronchitis", "Бронхит", 25, "Воспаление бронхов и сильный кашель.", p -> {
            eff(p, WEAKNESS, 0, 60);
            if (oneIn(20)) {
                msg(p, "§7Кхе-кхе!"); sound(p, SoundEvents.ENTITY_PLAYER_BREATH, 1f, 0.6f);
                eff(p, SLOWNESS, 2, 50); p.setSprinting(false);
            }
        }));
        add(disease("arthritis", "Артрит", 25, "Воспаление суставов: боль и скованность, особенно в дождь.", p -> {
            boolean rain = w(p).isRaining();
            eff(p, MINING_FATIGUE, rain ? 1 : 0, 60);
            if (rain) eff(p, SLOWNESS, 0, 60);
        }));
        add(disease("hypertension", "Гипертония", 25, "Повышенное давление: головокружение, потемнение в глазах.", p -> {
            if (oneIn(45)) {
                msg(p, "§cДавление скачет!");
                eff(p, NAUSEA, 0, 200); eff(p, WEAKNESS, 1, 200); eff(p, DARKNESS, 0, 100);
            }
        }));
        add(disease("chickenpox", "Ветрянка", 20, "Вирусная болезнь с сыпью и сильным зудом.", p -> {
            eff(p, WEAKNESS, 0, 60);
            if (oneIn(20)) { msg(p, "§7Зудит! Невозможно терпеть..."); eff(p, MINING_FATIGUE, 2, 60); }
        }));
        add(disease("adhd", "СДВГ", 20, "Гиперактивность и трудности с концентрацией.", p -> {
            eff(p, SPEED, 0, 60);
            if (oneIn(25)) { randomHotbarSlot(p); msg(p, "§eВы отвлеклись на что-то другое..."); }
        }));
        add(disease("diabetes", "Диабет", 18, "Нарушение обмена сахара в крови.", p -> {
            eff(p, HUNGER, 0, 60);
            if (p.getHungerManager().getFoodLevel() <= 8) {
                eff(p, WEAKNESS, 1, 60); eff(p, NAUSEA, 0, 100); eff(p, SLOWNESS, 0, 60);
            }
        }));
        add(disease("anemia", "Анемия", 15, "Малокровие: слабость и быстрая усталость.", p -> {
            eff(p, WEAKNESS, 0, 60);
            if (p.isSprinting() && oneIn(8)) {
                msg(p, "§cГоловокружение!"); eff(p, DARKNESS, 0, 80); eff(p, SLOWNESS, 1, 80);
            }
        }));
        add(disease("hypochondria", "Ипохондрия", 12, "Постоянный страх заболеть, даже когда всё хорошо.", p -> {
            if (oneIn(30)) { msg(p, HYPO[R.nextInt(HYPO.length)]); eff(p, NAUSEA, 0, 80); }
        }));
        add(disease("dyslexia", "Дислексия", 12, "Трудности с чтением: буквы в словах путаются.", p -> {
            if (oneIn(60)) msg(p, "§7Буквы расплываются перед глазами...");
        }));
        add(disease("paranoia", "Паранойя", 10, "Подозрительность и ощущение, что за вами следят.", p -> {
            if (oneIn(20)) {
                sound(p, SCARY[R.nextInt(SCARY.length)], 0.7f, 0.8f + R.nextFloat() * 0.4f);
                if (oneIn(3)) msg(p, "§8Вам кажется, что кто-то стоит у вас за спиной...");
            }
        }));
        add(disease("heatstroke", "Тепловой удар", 10, "Перегрев организма на солнце. Спасает головной убор.", p -> {
            ServerWorld world = w(p);
            if (world.isDay() && world.isSkyVisible(p.getBlockPos()) && p.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
                eff(p, NAUSEA, 0, 80); eff(p, WEAKNESS, 0, 60); eff(p, HUNGER, 0, 60);
                if (oneIn(10)) msg(p, "§6Солнце печёт! Нужен шлем или шапка.");
            }
        }));
        add(disease("dementia", "Деменция", 8, "Потеря памяти и мышления. Вещи путаются, названия теряют смысл.", p -> {
            if (oneIn(8)) {
                int n = 1 + R.nextInt(3);
                for (int i = 0; i < n; i++) shuffleInventory(p);
                if (oneIn(4)) msg(p, "§7Куда вы положили вещи?");
            }
        }));
        add(disease("malaria", "Малярия", 8, "Тропическая болезнь с волнами жара и озноба.", p -> {
            long t = w(p).getTime();
            if ((t / 1200L) % 4 == 0) {
                eff(p, WEAKNESS, 1, 60); eff(p, NAUSEA, 0, 100); eff(p, SLOWNESS, 1, 60);
                if (t % 1200L < 20L) msg(p, "§cПриступ малярии: озноб и жар!");
            }
        }));
        add(disease("hemeralopia", "Куриная слепота", 8, "Плохое зрение в сумерках и темноте.", p -> {
            if (dark(p, 7)) eff(p, DARKNESS, 0, 80);
        }));
        add(disease("sleepwalk", "Лунатизм", 7, "Хождение во сне.", p -> {
            if (night(p) && oneIn(8)) {
                randomPush(p, 0.5);
                if (oneIn(4)) msg(p, "§8Вы бредёте куда-то во сне...");
            }
        }));
        add(disease("tourette", "Синдром Туретта", 6, "Непроизвольные тики и выкрики.", p -> {
            if (oneIn(40)) {
                p.server.getPlayerManager().broadcast(
                        Text.literal("§7* " + p.getName().getString() + " дёргается и выкрикивает что-то невнятное *"), false);
                sound(p, SoundEvents.ENTITY_VILLAGER_NO, 1f, 1f);
            }
        }));
        add(disease("parkinson", "Болезнь Паркинсона", 6, "Дрожь в руках и скованность движений.", p -> {
            eff(p, MINING_FATIGUE, 0, 60); eff(p, SLOWNESS, 0, 60);
            if (oneIn(30) && !p.getMainHandStack().isEmpty()) {
                p.dropSelectedItem(false);
                msg(p, "§7Руки дрожат: вы уронили предмет.");
            }
        }));
        add(disease("amnesia", "Амнезия", 6, "Потеря памяти о недавних событиях.", p -> {
            if (oneIn(20)) { randomHotbarSlot(p); msg(p, "§7Что вы держали в руках?"); }
        }));
        add(disease("scurvy", "Цинга", 6, "Болезнь от нехватки витамина C: слабость, кровоточат дёсны.", p -> {
            eff(p, WEAKNESS, 0, 60); eff(p, HUNGER, 0, 60);
            if (oneIn(30)) { hurt(p, 1f); msg(p, "§cДёсны кровоточат."); }
        }));
        add(disease("epilepsy", "Эпилепсия", 5, "Хроническая болезнь с внезапными судорожными приступами.", p -> {
            if (oneIn(120)) {
                msg(p, "§4Припадок!");
                eff(p, NAUSEA, 0, 160); eff(p, SLOWNESS, 4, 120); eff(p, BLINDNESS, 0, 100); eff(p, WEAKNESS, 1, 160);
            }
        }));
        add(disease("narcolepsy", "Нарколепсия", 4, "Внезапные приступы неудержимого сна.", p -> {
            if (oneIn(100)) {
                msg(p, "§8Вы внезапно уснули...");
                eff(p, SLOWNESS, 6, 100); eff(p, BLINDNESS, 0, 100);
            }
        }));
        add(disease("plague", "Чума", 3, "Опасная инфекция: жар, слабость, истощение.", p -> {
            eff(p, WEAKNESS, 1, 60); eff(p, HUNGER, 1, 60); eff(p, SLOWNESS, 0, 60); eff(p, POISON, 0, 60);
        }));

        for (Condition c : ALL) BY_ID.put(c.id, c);
    }
}
