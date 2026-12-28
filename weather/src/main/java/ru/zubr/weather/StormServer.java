package ru.zubr.weather;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Что буря делает с миром. */
public final class StormServer {
    private StormServer() {}

    public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        float power = Storm.power(level);
        if (power < 0.05F) return;
        RandomSource r = level.random;
        float gust = Storm.gust(level, 0.0F) * power;
        Vec3 wind = Storm.wind(level);

        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            Storm.Kind kind = Storm.kind(level, p.blockPosition());
            if (kind == Storm.Kind.NONE) continue;

            if (kind == Storm.Kind.SNOW) blizzard(level, p, power, r);
            if (kind == Storm.Kind.SAND) sandstorm(level, p, power);
            if (kind == Storm.Kind.RAIN) hurricane(level, p, power, r);
            if (kind != Storm.Kind.SNOW && r.nextInt(6000) == 0 && power > 0.8F) spawnTornado(p, false);

            // Лежащие вещи уносит ветром
            if (level.getGameTime() % 2 == 0) {
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(24.0D, 12.0D, 24.0D))) {
                    if (Storm.windy(level, item.position().add(0.0D, 0.3D, 0.0D))) {
                        item.setDeltaMovement(item.getDeltaMovement().add(wind.scale(0.022D * gust)));
                        item.hasImpulse = true;
                    }
                }
            }
        }
    }

    /** Песок сечёт того, кто без шлема, и мешает идти. */
    private static void sandstorm(ServerLevel level, ServerPlayer p, float power) {
        if (p.isCreative() || p.tickCount % 20 != 0 || power < 0.5F || p.isInWater() || !Storm.windy(level, p.getEyePosition())) return;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0, true, false));
        boolean covered = !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        if (!covered && p.tickCount % 80 == 0) p.hurt(level.damageSources().flyIntoWall(), 1.0F);
        if (!covered && Storm.squall(level) > 0.3F) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, true, false));
    }

    /** Мороз забирает тепло на открытом месте. Спасают кожаная одежда, стена с наветренной стороны и огонь рядом. */
    private static void blizzard(ServerLevel level, ServerPlayer p, float power, RandomSource r) {
        if (!p.isCreative() && p.canFreeze() && Storm.windy(level, p.getEyePosition())) {
            boolean warm = level.getBrightness(LightLayer.BLOCK, p.blockPosition()) >= 11;
            if (!warm) {
                // Игра сама отогревает на 2 в тик. Полное замерзание примерно за 15 секунд, дальше урон
                p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 4, p.getTicksFrozen() + 2 + (r.nextFloat() < 0.5F * power + 0.4F * Storm.squall(level) ? 1 : 0)));
                if (p.isFullyFrozen() && p.tickCount % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, true, false));
            }
        }
        // Снег ложится быстрее обычного
        for (int i = 0; i < 3; i++) {
            BlockPos pos = p.blockPosition().offset(r.nextInt(65) - 32, 0, r.nextInt(65) - 32);
            if (level.isLoaded(pos) && r.nextFloat() < 0.35F * power) level.tickPrecipitation(pos);
        }
    }

    private static void hurricane(ServerLevel level, ServerPlayer p, float power, RandomSource r) {
        // Далёкие молнии только для вида: домов не поджигают
        if (r.nextInt(420) == 0 && r.nextFloat() < power) {
            double a = r.nextDouble() * Math.PI * 2.0D, d = 40.0D + r.nextInt(80);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(p.getX() + Math.cos(a) * d, 0.0D, p.getZ() + Math.sin(a) * d));
            LightningBolt bolt = level.isLoaded(at) ? EntityType.LIGHTNING_BOLT.create(level) : null;
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(at));
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        // Шквал срывает крыши, если стоит мод на разрушения
        float squall = Storm.squall(level);
        if (squall > 0.3F && level.getGameTime() % 3 == 0 && RuinsLink.here() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            for (int i = 0; i < 9; i++) {
                BlockPos at = p.blockPosition().offset(r.nextInt(57) - 28, 0, r.nextInt(57) - 28);
                if (level.isLoaded(at)) RuinsLink.gale(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at).below(), Storm.wind(level), 0.25F + 0.5F * squall * power);
            }
        }
        // Порывы срывают листья
        if (r.nextInt(50) == 0 && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p.blockPosition().offset(r.nextInt(49) - 24, 0, r.nextInt(49) - 24)).below();
            if (level.isLoaded(top) && level.getBlockState(top).is(BlockTags.LEAVES)) level.destroyBlock(top, false);
        }
    }

    /** Ставит смерч поодаль от игрока и пускает его мимо. */
    public static boolean spawnTornado(ServerPlayer p, boolean force) {
        ServerLevel level = p.serverLevel();
        if (!force && !level.getEntitiesOfClass(TornadoEntity.class, p.getBoundingBox().inflate(260.0D)).isEmpty()) return false;
        if (Storm.kind(level, p.blockPosition()) == Storm.Kind.NONE) return false;
        RandomSource r = level.random;
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D, d = force ? 38.0D : 70.0D + r.nextInt(30);
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * d, 0.0D, p.getZ() + Math.sin(a) * d);
            if (!level.isLoaded(at)) continue;
            TornadoEntity t = ZubrWeather.TORNADO.get().create(level);
            if (t == null) return false;
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            t.moveTo(Vec3.atBottomCenterOf(at));
            // Идёт не прямо на игрока, а мимо него
            t.aim(p.position().add((r.nextDouble() - 0.5D) * 50.0D, 0.0D, (r.nextDouble() - 0.5D) * 50.0D));
            return level.addFreshEntity(t);
        }
        return false;
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("storm").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> start(c.getSource().getLevel(), 300))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 3600)).executes(c ->
                                start(c.getSource().getLevel(), IntegerArgumentType.getInteger(c, "seconds")))))
                .then(Commands.literal("stop").executes(c -> {
                    c.getSource().getServer().overworld().setWeatherParameters(6000, 0, false, false);
                    return 1;
                }))
                .then(Commands.literal("tornado").executes(c -> {
                    if (spawnTornado(c.getSource().getPlayerOrException(), true)) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.zubrweather.no_place"));
                    return 0;
                })));
    }

    private static int start(ServerLevel level, int seconds) {
        level.getServer().overworld().setWeatherParameters(0, seconds * 20, true, true);
        return 1;
    }
}
