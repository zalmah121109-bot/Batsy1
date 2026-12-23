package ru.betsy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Бэтси: обгоревшая заводная летучая мышь. Поведение зависит от стадии. */
public class BetsyEntity extends Monster {
    public static final int WATCH = 1, STALK = 2, HUNT = 3, BEDSIDE = 4;
    /** Сколько тиков нужно простоять в маске рядом с ним, чтобы он ушёл. */
    private static final int MASK_TICKS = 50;

    private UUID victim;
    private int stage = HUNT;
    private int life;
    private int seenTicks;
    private int maskTicks;
    private int hitCooldown;
    private int leapCooldown = 80;
    private int silence;
    private Vec3 heard;
    private int blockedChecks;
    private int ambushTicks;
    private int flyTicks;
    private BlockPos hideout;
    private BlockPos shade;
    private int sunTicks;
    private Vec3 lastTargetPos;
    private Vec3 targetStep = Vec3.ZERO;
    private final Set<String> learned = new HashSet<>();
    private boolean patient;
    private boolean charging;
    private int leapTicks;
    private boolean scared;
    private int stunned;

    public BetsyEntity(EntityType<? extends BetsyEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
        Platform.setStepHeight(this, 1.3F); // ступеньки в блок берёт с ходу, без прыжков
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.43D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return !isSecondForm() && super.canUse(); // болотная форма ныряет, а не всплывает
            }
        });
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
    }

    public void setup(ServerPlayer player, int newStage) {
        victim = player.getUUID();
        stage = newStage;
        setAggressive(newStage == HUNT);
    }

    /** Висит под потолком. Флаг «без гравитации» сам синхронизируется с клиентом. */
    public boolean isHanging() {
        return isNoGravity() && !isAggressive();
    }

    /** Болотная форма для погони. Используется готовый флаг моба «левша», он сам передаётся клиенту. */
    public boolean isSecondForm() {
        return isLeftHanded();
    }

    private void transform(ServerLevel level) {
        if (isSecondForm()) return;
        setLeftHanded(true);
        // Болотная бьёт чуть сильнее
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(13.0D);
        playSound(ModSounds.MORPH.get(), 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5D, getZ(), 30, 0.4D, 0.9D, 0.4D, 0.02D);
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1.5D, getZ(), 40, 0.4D, 0.9D, 0.4D, 0.1D);
    }

    /** Сколько раз эта уловка уже срабатывала против неё. */
    private static int knows(Player target, String trick) {
        return target instanceof ServerPlayer sp ? Memory.get(sp, trick) : 0;
    }

    /** За одно появление каждая уловка запоминается один раз. */
    private void learn(Player target, String trick) {
        if (!(target instanceof ServerPlayer sp) || !learned.add(trick)) return;
        if (trick.equals(Memory.SHELTER)) Memory.learnShelter(sp);
        else Memory.learn(sp, trick);
    }

    /** Сразу появляется в засаде у двери знакомого укрытия и терпеливо ждёт. */
    public void lurk(ServerPlayer player, BlockPos at) {
        setup(player, HUNT);
        setAggressive(false);
        setShiftKeyDown(true);
        hideout = at;
        patient = true;
        life = 40;
    }

    /** Стоит у кровати только что проснувшегося игрока. */
    private void tickBedside(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        if (life == 5 || life % 70 == 0) playSound(ModSounds.BREATH.get(), 1.0F, 0.8F);
        if (isSeenBy(target)) seenTicks++;
        if (seenTicks < 30 && distanceTo(target) < 6 && life < 300) return;
        boolean attack = target instanceof ServerPlayer sp && Director.stage(sp) >= 3 && getRandom().nextInt(3) == 0;
        if (attack) {
            startHunt();
        } else {
            if (target instanceof ServerPlayer sp && isSeenBy(target)) Platform.sendScare(sp, 0);
            vanish(level);
        }
    }

    private void startHunt() {
        stage = HUNT;
        life = 0;
        setAggressive(true);
    }

    /** Тикающая игрушка перебивает шаги игрока, пока она не выучила этот трюк. */
    private ItemEntity lure(ServerLevel level, Player target) {
        int known = knows(target, Memory.LURE);
        if (known >= 5) return null;
        ItemEntity toy = ToyItem.nearest(level, this, 32.0D);
        if (toy == null) return null;
        // Опытная выбирает того, кто ближе
        if (known >= 2 && distanceTo(target) < distanceTo(toy)) return null;
        return distanceTo(target) < 4 && hasLineOfSight(target) ? null : toy;
    }

    /** Бежит к игрушке и ломает её. */
    private void chaseLure(ServerLevel level, Player target, ItemEntity toy) {
        heard = toy.position();
        silence = 0;
        blockedChecks = 0;
        getLookControl().setLookAt(toy.getX(), toy.getY(), toy.getZ());
        if (life % 5 == 0) runTo(toy.position(), 1.0D);
        if (distanceTo(toy) > 2.2F) return;
        level.sendParticles(ParticleTypes.CRIT, toy.getX(), toy.getY() + 0.2D, toy.getZ(), 20, 0.2D, 0.2D, 0.2D, 0.2D);
        playSound(ModSounds.STEP.get(), 1.5F, 1.6F);
        toy.discard();
        stunned = 50; // растерянно вслушивается
        heard = position();
        silence = 21;
        learn(target, Memory.LURE);
    }

    /** Болотная форма в воде быстрее, чем на берегу кажется безопасным. */
    private void tickSwim(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        setAirSupply(getMaxAirSupply());
        Vec3 goal = target.isInWater() ? target.position().add(0.0D, -0.6D, 0.0D) : heard.add(0.0D, 0.8D, 0.0D);
        Vec3 to = goal.subtract(position());
        Vec3 push = to.lengthSqr() > 0.4D ? to.normalize().scale(0.1D) : Vec3.ZERO;
        if (horizontalCollision) push = push.add(0.0D, 0.16D, 0.0D);
        setDeltaMovement(getDeltaMovement().scale(0.8D).add(push));
        hasImpulse = true;
        if (life % 30 == 0) level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 1.5D, getZ(), 12, 0.4D, 0.5D, 0.4D, 0.05D);
        if (inReach(target)) strike(level, target, 0.0F);
    }

    /** Летит к игроку, который забрался наверх. */
    public boolean isFlying() {
        return isNoGravity() && isAggressive();
    }

    /** Затаился у укрытия. Флаг приседания тоже синхронизируется сам. */
    public boolean isHiding() {
        return isShiftKeyDown();
    }

    /** Со стадией WATCH только наблюдает с дерева, с HUNT срывается и нападает. */
    public void hang(ServerPlayer player, int newStage) {
        setup(player, newStage);
        setAggressive(false);
        setNoGravity(true);
    }

    private void tickHang(ServerLevel level, Player target) {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        faceTarget(target);
        if (isSeenBy(target)) seenTicks++;
        if (stage == WATCH) {
            // На дереве: молча следит и пропадает, если подойти или долго смотреть
            if (seenTicks > 100 || dx * dx + dz * dz < 36.0D || life > 2400) vanish(level);
            return;
        }
        if (life % 80 == 0) playSound(ModSounds.TICKING.get(), 0.7F, 0.6F);
        boolean close = dx * dx + dz * dz < 20.0D && target.getY() < getY() + 2.0D && hasLineOfSight(target);
        if (close || seenTicks > 60) {
            drop(target);
        } else if (life > 1200) {
            vanish(level);
        }
    }

    /** Срывается с потолка и через секунду бросается в погоню. */
    private void drop(Player target) {
        setNoGravity(false);
        setAggressive(true);
        life = 20;
        seenTicks = 0;
        playSound(ModSounds.SCREAM.get(), 1.0F, 0.7F);
        if (target != null) {
            Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 0.01D) setDeltaMovement(to.normalize().scale(0.35D));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // Плавные переходы между позами, считаются только на клиенте
    public static final int POSE_HANG = 0, POSE_HIDE = 1, POSE_AIR = 2, POSE_FLAP = 3, POSE_ANGRY = 4, POSE_SPEED = 5, POSE_FORM = 6, POSE_SLOPE = 7;
    private final float[] poseNow = new float[8];
    private final float[] poseOld = new float[8];
    private int airTicks;
    private float visualYaw, turnNow, turnOld;

    /** Насколько видимый поворот корпуса отстаёт от настоящего, в градусах: сглаживает резкие развороты. */
    public float turnLag(float partial) {
        return Mth.lerp(partial, turnOld, turnNow);
    }


    public float pose(int i, float partial) {
        return Mth.lerp(partial, poseOld[i], poseNow[i]);
    }

    private void tickPoses() {
        double dx = getX() - xo, dz = getZ() - zo;
        boolean flying = isFlying();
        double dy = getY() - yo;
        airTicks = onGround() || isInWater() ? 0 : airTicks + 1;
        // Перепонки раскрывает только в настоящем прыжке, а не на каждой ступеньке
        boolean leaping = airTicks > 8 || airTicks > 0 && dy > 0.2D;
        float[] goal = {
            isHanging() ? 1.0F : 0.0F,
            isHiding() ? 1.0F : 0.0F,
            flying || isAggressive() && (leaping || isInWater()) ? 1.0F : 0.0F,
            flying ? 1.0F : 0.0F,
            isAggressive() ? 1.0F : 0.0F,
            (float) Math.min(1.0D, Math.sqrt(dx * dx + dz * dz) / 0.3D),
            isSecondForm() ? 1.0F : 0.0F,
            flying || leaping ? 0.0F : (float) Mth.clamp(dy / 0.35D, -1.0D, 1.0D)
        };
        for (int i = 0; i < goal.length; i++) {
            // Только что появилась: сразу в нужной позе, без перехода
            poseNow[i] = tickCount < 3 ? goal[i] : poseNow[i] + (goal[i] - poseNow[i]) * (i == POSE_SPEED ? 0.15F : i == POSE_FORM ? 0.12F : i == POSE_AIR || i == POSE_SLOPE ? 0.2F : 0.3F);
            if (Math.abs(goal[i] - poseNow[i]) < 0.01F) poseNow[i] = goal[i];
        }
        visualYaw = tickCount < 3 ? yBodyRot : visualYaw + Mth.wrapDegrees(yBodyRot - visualYaw) * 0.35F;
        turnNow = Mth.clamp(Mth.wrapDegrees(visualYaw - yBodyRot), -110.0F, 110.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        System.arraycopy(poseNow, 0, poseOld, 0, poseNow.length);
        turnOld = turnNow;
        tickPoses();
        if (tickCount < 3) System.arraycopy(poseNow, 0, poseOld, 0, poseNow.length);
    }

    /** Корпус дымит, а в погоне ещё и искрит. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && !isHiding() && !isHanging() && getRandom().nextInt(4) == 0) {
            double x = getRandomX(0.5D), y = getY() + 0.8D + getRandom().nextDouble() * 1.8D, z = getRandomZ(0.5D);
            level().addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.03D, 0.0D);
            if (isAggressive()) level().addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        life++;
        if (hitCooldown > 0) hitCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (leapTicks > 0) leapTicks--;

        Player target = findVictim(level);
        if (target == null || !target.isAlive() || target.isSpectator() || distanceTo(target) > 80) {
            if (life > 20) vanish(level);
            return;
        }
        if (isHanging()) {
            if (!tickSun(level)) tickHang(level, target);
            return;
        }
        if (life > (stage == WATCH ? 800 : stage == STALK ? 1800 : 2400)) {
            vanish(level);
            return;
        }
        getLookControl().setLookAt(target, 60.0F, 60.0F);

        if (stage == BEDSIDE) {
            tickBedside(level, target);
            return;
        }
        if (tickSun(level)) return;
        if (stage == WATCH) {
            tickWatch(level, target);
        } else if (!tickMask(level, target)) {
            if (stage == STALK) tickStalk(level, target);
            else tickHunt(level, target);
        }
    }

    /** Прямой солнечный свет: день, нет дождя, над точкой открытое небо. */
    public static boolean inSun(ServerLevel level, BlockPos pos) {
        return level.isDay() && !level.isRaining() && level.canSeeSky(pos);
    }

    /** На солнце горит, теряет здоровье и бежит в тень, а если тени нет, исчезает. */
    private boolean tickSun(ServerLevel level) {
        if (!inSun(level, BlockPos.containing(getX(), getEyeY(), getZ()))) {
            sunTicks = 0;
            shade = null;
            return false;
        }
        if (sunTicks++ == 0) {
            setNoGravity(false);
            setShiftKeyDown(false);
            setAggressive(false);
            playSound(ModSounds.SCREAM.get(), 1.4F, 1.25F);
        }
        if (sunTicks % 5 == 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.8D, getZ(), 6, 0.35D, 0.8D, 0.35D, 0.02D);
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.8D, getZ(), 3, 0.35D, 0.8D, 0.35D, 0.01D);
        }
        if (sunTicks % 20 == 0) hurt(damageSources().onFire(), 8.0F);
        if (!isAlive()) return true;
        if (shade == null && sunTicks % 10 == 1) shade = findShade(level);
        if (sunTicks > 120 || shade == null && sunTicks > 40) {
            vanish(level);
        } else if (shade != null && sunTicks % 5 == 1) {
            getNavigation().moveTo(shade.getX() + 0.5D, shade.getY(), shade.getZ() + 0.5D, 0.98D);
        }
        return true;
    }

    private BlockPos findShade(ServerLevel level) {
        int paths = 0;
        for (int i = 0; i < 60 && paths < 5; i++) {
            BlockPos pos = blockPosition().offset(getRandom().nextInt(29) - 14, getRandom().nextInt(9) - 4, getRandom().nextInt(29) - 14);
            BlockPos under = pos.below();
            if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) continue;
            if (!isFree(level, pos) || !isFree(level, pos.above()) || !isFree(level, pos.above(2)) || inSun(level, pos.above(2))) continue;
            paths++;
            if (canWalkTo(pos)) return pos;
        }
        return null;
    }

    private Player findVictim(ServerLevel level) {
        if (victim == null) {
            // Призван яйцом: берём ближайшего игрока и сразу охотимся
            Player p = level.getNearestPlayer(this, 64.0D);
            if (p != null) {
                victim = p.getUUID();
                setAggressive(stage == HUNT);
            }
            return p;
        }
        return level.getPlayerByUUID(victim);
    }

    /** Стадия 1: стоит вдалеке и исчезает, если на него смотреть. */
    private void tickWatch(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        if (isSeenBy(target)) seenTicks++;
        if (seenTicks > 30 || distanceTo(target) < 10) vanish(level);
    }

    /** Стадия 2: крадётся, пока на него не смотрят, и гасит свет. */
    private void tickStalk(ServerLevel level, Player target) {
        if (inSun(level, target.blockPosition().above())) {
            vanish(level);
            return;
        }
        if (isSeenBy(target)) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            faceTarget(target);
            // Под долгим взглядом отступает
            if (++seenTicks > 160) vanish(level);
            return;
        }
        ItemEntity toy = lure(level, target);
        if (toy != null) {
            chaseLure(level, target, toy);
            return;
        }
        if (life % 5 == 0) {
            // Чёрная форма заходит со спины
            Vec3 back = target.position().subtract(target.getViewVector(1.0F).multiply(2.0D, 0.0D, 2.0D));
            if (distanceTo(target) < 6 || !getNavigation().moveTo(back.x, back.y, back.z, 0.77D)) getNavigation().moveTo(target, 0.77D);
        }
        if (life % 15 == 0) snuffLight(level);
        if (life % 160 == 0) playSound(ModSounds.BREATH.get(), 0.45F, 0.9F);
        if (inReach(target)) {
            strike(level, target, 5.0F);
            vanish(level);
        }
    }

    /** Стадия 3: открытая погоня. */
    private void tickHunt(ServerLevel level, Player target) {
        if (isHiding()) {
            tickAmbush(level, target);
            return;
        }
        if (inSun(level, target.blockPosition().above())) {
            // На свет не выходит: ждёт в тени, пока игрок не вернётся или не сядет солнце
            setNoGravity(false);
            startAmbush(level, target);
            return;
        }
        setAggressive(true);
        if (stunned > 0) {
            stunned--;
            getNavigation().stop();
            lastTargetPos = target.position();
            if (inReach(target)) strike(level, target, 0.0F);
            return;
        }
        if (life == 2) playSound(ModSounds.BELL.get(), 4.0F, 1.0F);
        if (life >= 18) transform(level);
        if (life < 40) {
            // Две секунды после удара колокола, чтобы успеть надеть маску
            getNavigation().stop();
            faceTarget(target);
            return;
        }
        ItemEntity toy = isFlying() ? null : lure(level, target);
        if (toy != null) {
            chaseLure(level, target, toy);
            if (inReach(target)) strike(level, target, 0.0F);
            return;
        }
        // Он почти слеп: идёт туда, где слышал игрока в последний раз
        if (heard == null || hears(target)) {
            heard = target.position();
            silence = 0;
        } else {
            silence++;
        }
        if (silence > 20 && !hasLineOfSight(target)) getLookControl().setLookAt(heard.x, heard.y + 1.0D, heard.z);
        if (silence > 20 && life % 100 == 50) playSound(ModSounds.BREATH.get(), 1.6F, 0.8F);
        if (silence > 40 && life % 100 == 0) {
            // Эхолокация находит и неподвижного игрока, если между ними нет стены
            playSound(ModSounds.ECHO.get(), 2.0F, 1.0F);
            // Кто часто замирает, того ищет дальше и дольше
            if (distanceTo(target) < 10 + 3 * knows(target, Memory.QUIET) && hasLineOfSight(target)) {
                heard = target.position();
                silence = 0;
            }
        }
        if (silence > 260 + 60 * knows(target, Memory.QUIET)) {
            learn(target, Memory.QUIET);
            vanish(level);
            return;
        }
        if (isFlying()) {
            tickFly(level, target);
            return;
        }
        if (isSecondForm() && isInWater()) {
            tickSwim(level, target);
            return;
        }
        if (isSecondForm() && target.isInWater() && silence == 0 && distanceTo(target) < 9) {
            // Прыгает в воду следом
            getNavigation().stop();
            getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0D);
            if (inReach(target)) strike(level, target, 0.0F);
            return;
        }
        if (life % 20 == 0 && onGround() && distanceTo(target) < 24) {
            blockedChecks = canWalkTo(groundUnder(level, target)) ? 0 : blockedChecks + 1;
        }
        if (blockedChecks >= (knows(target, Memory.HIGH) >= 2 ? 2 : 3)) {
            // Пешком не добраться: взлететь или устроить засаду
            blockedChecks = 0;
            if (canFlyTo(level, target)) {
                learn(target, Memory.HIGH);
                flyTicks = 0;
                setNoGravity(true);
                playSound(ModSounds.FLAP.get(), 2.0F, 0.8F);
            } else {
                learn(target, Memory.SHELTER);
                startAmbush(level, target);
            }
            return;
        }
        keepPace();
        if (silence < 100 && chargeAt(level, target)) {
            getNavigation().stop();
        } else if (life % 6 == 0) {
            boolean near = position().distanceToSqr(heard) < 2.5D;
            if (silence > 0 && near) getNavigation().stop();
            else runTo(heard, distanceTo(target) > 16 ? 1.1D : 1.0D);
        }
        if (life % 40 == 0) playSound(ModSounds.TICKING.get(), 1.6F, 1.3F);
        if (life % 20 == 0) snuffLight(level);
        tryLeap(target);
        if (inReach(target)) strike(level, target, 0.0F);
    }

    /** Бегущий вприпрыжку игрок то и дело в воздухе: важна земля под ним. */
    private static BlockPos groundUnder(ServerLevel level, Player target) {
        BlockPos pos = target.blockPosition();
        for (int i = 0; i < 3 && isFree(level, pos.below()); i++) pos = pos.below();
        return pos;
    }

    /** Новый путь начинается с центра её же блока, из-за чего она дёргалась назад. */
    private void runTo(Vec3 to, double speed) {
        if (!getNavigation().moveTo(to.x, to.y, to.z, speed)) return;
        Path path = getNavigation().getPath();
        if (path == null) return;
        // Пропускаем точки, которые остались сбоку или за спиной
        int i = path.getNextNodeIndex();
        while (i + 1 < path.getNodeCount()) {
            Vec3 at = path.getEntityPosAtNode(this, i), next = path.getEntityPosAtNode(this, i + 1);
            if (at.subtract(position()).multiply(1, 0, 1).dot(next.subtract(at)) > 0.05D) break;
            i++;
        }
        path.setNextNodeIndex(i);
    }

    private boolean canWalkTo(BlockPos pos) {
        Path path = getNavigation().createPath(pos, 1);
        return path != null && path.canReach();
    }

    /** Игрок выше, и к нему есть открытый путь по воздуху. */
    private boolean canFlyTo(ServerLevel level, Player target) {
        if (target.getY() - getY() < 2.5D) return false;
        return hasLineOfSight(target) || level.canSeeSky(blockPosition().above(2)) && level.canSeeSky(target.blockPosition().above());
    }

    private void tickFly(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        flyTicks++;
        if (flyTicks % 14 == 0) playSound(ModSounds.FLAP.get(), 1.5F, 1.1F);

        // Не видит игрока за краем крыши: сначала набирает высоту, потом заходит сверху
        Vec3 goal = heard.add(0.0D, 0.4D, 0.0D);
        if (!hasLineOfSight(target)) {
            goal = getY() < heard.y + 3.0D ? new Vec3(getX(), heard.y + 4.0D, getZ()) : heard.add(0.0D, 3.0D, 0.0D);
        }
        Vec3 to = goal.subtract(position());
        Vec3 push = to.lengthSqr() > 0.5D ? to.normalize().scale(0.09D) : Vec3.ZERO;
        if (horizontalCollision) push = push.add(0.0D, 0.12D, 0.0D);
        setDeltaMovement(getDeltaMovement().scale(0.8D).add(push));
        hasImpulse = true;

        if (inReach(target)) strike(level, target, 0.0F);

        boolean floor = !level.getBlockState(blockPosition().below()).getCollisionShape(level, blockPosition().below()).isEmpty();
        if (flyTicks > 20 && floor && Math.abs(target.getY() - getY()) < 1.5D) {
            setNoGravity(false); // сел на ту же площадку и бежит дальше
        } else if (flyTicks > 500) {
            setNoGravity(false);
            startAmbush(level, target);
        }
    }

    /** Ищет место рядом с укрытием, которого игрок не видит, и прячется там. */
    private void startAmbush(ServerLevel level, Player target) {
        hideout = null;
        int paths = 0;
        // Знакомое укрытие: садится ждать прямо у двери
        BlockPos door = target instanceof ServerPlayer sp && Memory.knowsShelter(sp) ? Traces.nearestDoor(sp, 7) : null;
        Vec3 center = door == null ? target.position() : Vec3.atBottomCenterOf(door);
        for (int i = 0; i < 80 && hideout == null && paths < 10; i++) {
            double angle = getRandom().nextDouble() * Math.PI * 2, dist = door == null ? 4 + getRandom().nextInt(8) : 2 + getRandom().nextInt(4);
            BlockPos top = BlockPos.containing(center.x + Math.cos(angle) * dist, center.y + 3, center.z + Math.sin(angle) * dist);
            for (int dy = 0; dy < 10; dy++) {
                BlockPos pos = top.below(dy), under = pos.below();
                if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) continue;
                if (!isFree(level, pos) || !isFree(level, pos.above()) || !isFree(level, pos.above(2))) continue;
                if (inSun(level, pos.above(2)) || canBeSeenAt(level, target, pos)) continue;
                paths++;
                if (canWalkTo(pos)) hideout = pos;
                break;
            }
        }
        ambushTicks = 0;
        setAggressive(false);
        setShiftKeyDown(true);
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    private boolean canBeSeenAt(ServerLevel level, Player target, BlockPos pos) {
        Vec3 spot = Vec3.atBottomCenterOf(pos).add(0.0D, 1.5D, 0.0D);
        return level.clip(new ClipContext(target.getEyePosition(), spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    /** Засада: сидит тихо, пока игрок не выйдет или не откроет проход. До пяти минут. */
    private void tickAmbush(ServerLevel level, Player target) {
        life--; // время погони в засаде не идёт
        if (++ambushTicks > 6000) {
            vanish(level);
            return;
        }
        boolean arrived = hideout == null || position().distanceToSqr(Vec3.atBottomCenterOf(hideout)) < 2.0D;
        if (arrived) {
            getNavigation().stop();
            faceTarget(target);
            // Изредка тихо скребётся, чтобы игрок не был уверен, что он ушёл
            if (getRandom().nextInt(500) == 0) playSound(ModSounds.STEP.get(), 0.35F, 0.6F);
            if (getRandom().nextInt(700) == 0) playSound(ModSounds.BREATH.get(), 0.4F, 0.75F);
            if (ambushTicks % 900 == 450 && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) Traces.scratchAt(level, blockPosition().above(), getRandom());
        } else if (ambushTicks % 10 == 0) {
            getNavigation().moveTo(hideout.getX() + 0.5D, hideout.getY(), hideout.getZ() + 0.5D, 0.7D);
        }
        if (ambushTicks % 10 == 0) {
            ItemEntity toy = lure(level, target);
            if (toy != null && canWalkTo(toy.blockPosition())) {
                pounce(target);
                return;
            }
        }
        if (patient) {
            // У знакомой двери ждёт, пока игрок не подойдёт сам, но не вечно
            // Вплотную чует и за углом, лишь бы можно было дойти
            boolean close = distanceTo(target) < 5.5F && hasLineOfSight(target)
                    || ambushTicks % 10 == 0 && distanceTo(target) < 3.8F && canWalkTo(target.blockPosition());
            if (!close && ambushTicks < 2400) return;
            patient = false;
        }
        if (ambushTicks < 60 || ambushTicks % 20 != 0 || inSun(level, target.blockPosition().above())) return;
        if (canFlyTo(level, target)) {
            pounce(target);
            blockedChecks = 3;
        } else if (onGround() && canWalkTo(target.blockPosition()) && (distanceTo(target) < 12 || ambushTicks > 600)) {
            pounce(target);
        }
    }

    private void pounce(Player target) {
        setShiftKeyDown(false);
        setAggressive(true);
        life = Math.max(life, 40);
        heard = target.position();
        silence = 0;
        blockedChecks = 0;
        leapCooldown = 0;
        if (distanceTo(target) < 12) playSound(ModSounds.SCREAM.get(), 1.0F, 0.85F);
    }

    /** Бег слышно далеко, шаг ближе, крадущегося почти не слышно, стоящего не слышно вовсе. */
    private boolean hears(Player target) {
        Vec3 now = target.position();
        double moved = lastTargetPos == null ? 1.0D : now.distanceTo(lastTargetPos);
        if (lastTargetPos != null && moved < 2.0D) targetStep = targetStep.scale(0.6D).add(now.subtract(lastTargetPos).scale(0.4D));
        lastTargetPos = now;
        double range = 3.0D;
        if (moved > 0.02D && !target.isShiftKeyDown()) range = target.isSprinting() ? 40.0D : 22.0D;
        return distanceTo(target) < range;
    }

    /** На спуске не парит над ступеньками, а прижимается к земле и не теряет скорости. */
    private void keepPace() {
        if (onGround() || isInWater() || leapTicks > 0) return;
        Vec3 v = getDeltaMovement();
        double speed = v.horizontalDistance();
        if (speed < 0.05D || horizontalCollision) return;
        double k = Math.max(1.0D, 0.36D / speed);
        setDeltaMovement(v.x * k, Math.min(v.y, -0.5D), v.z * k);
    }

    /** Вблизи бежит прямо на игрока и чуть впереди него, а не по его следам. Ступеньки не мешают. */
    private boolean chargeAt(ServerLevel level, Player target) {
        Vec3 aim = silence == 0 ? target.position().add(targetStep.x * 5, 0, targetStep.z * 5) : heard;
        Vec3 dir = aim.subtract(position()).multiply(1, 0, 1);
        if (!onGround()) {
            // Соскочила со ступеньки: не сбивается с курса
            if (charging) getMoveControl().setWantedPosition(aim.x, getY(), aim.z, 1.0D);
            return charging;
        }
        charging = false;
        if (distanceTo(target) > 16 || Math.abs(target.getY() - getY()) > 4.5D || !hasLineOfSight(target)) return false;
        double length = dir.length();
        if (length < 0.6D) return silence == 0;
        dir = dir.normalize();
        double floor = getY();
        for (int i = 1; i <= Math.min(3, (int) Math.ceil(length)); i++) {
            // Впереди яма, вода или стена: пусть решает обычный поиск пути
            BlockPos step = BlockPos.containing(getX() + dir.x * i, floor + 1.1D, getZ() + dir.z * i);
            int down = 0;
            while (down < 4 && !level.getBlockState(step.below()).isFaceSturdy(level, step.below(), Direction.UP)) {
                step = step.below();
                down++;
            }
            if (down == 4 || !isFree(level, step) || !isFree(level, step.above()) || !isFree(level, step.above(2))) return false;
            floor = step.getY();
        }
        getMoveControl().setWantedPosition(aim.x, getY(), aim.z, 1.0D);
        charging = true;
        return true;
    }

    /** Прыжок на расправленных перепонках. */
    private void tryLeap(Player target) {
        float dist = distanceTo(target);
        if (leapCooldown > 0 || silence > 5 || !onGround() || dist < 6 || dist > 12 || Math.abs(target.getY() - getY()) > 1.1D || !hasLineOfSight(target)) return;
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(to.x * 1.05D, 0.34D, to.z * 1.05D);
        hasImpulse = true;
        leapTicks = 16;
        leapCooldown = isSecondForm() ? 110 : 140;
        playSound(ModSounds.FLAP.get(), 2.0F, 1.0F);
    }

    /** Маска: вблизи останавливает его, а затем прогоняет. */
    private boolean tickMask(ServerLevel level, Player target) {
        if (!MaskItem.isWorn(target) || distanceTo(target) > 7 || isHiding() && !hasLineOfSight(target)) {
            maskTicks = 0;
            return false;
        }
        getNavigation().stop();
        if (isFlying()) setDeltaMovement(getDeltaMovement().scale(0.5D));
        faceTarget(target);
        if (maskTicks == 0) playSound(ModSounds.TICKING.get(), 1.0F, 0.6F);
        // Чем чаще спасала маска, тем дольше она присматривается. После трёх раз замечает и движение
        int known = knows(target, Memory.MASK);
        double moved = lastTargetPos == null ? 0.0D : target.position().distanceTo(lastTargetPos);
        lastTargetPos = target.position();
        if (known < 3 || moved < 0.03D) maskTicks++;
        else maskTicks = Math.max(1, maskTicks - 2);
        if (maskTicks >= MASK_TICKS + 25 * known) {
            learn(target, Memory.MASK);
            vanish(level);
        }
        return true;
    }

    private boolean inReach(Player target) {
        return hitCooldown == 0 && distanceTo(target) < 2.6F && hasLineOfSight(target);
    }

    private void strike(ServerLevel level, Player target, float fixedDamage) {
        hitCooldown = 50;
        // Лицо на весь экран при первом ударе, дальше только изредка
        if (target instanceof ServerPlayer sp && (!scared || getRandom().nextInt(4) == 0)) Platform.sendScare(sp, getRandom().nextInt(4) + (isSecondForm() ? 4 : 0));
        scared = true;
        if (fixedDamage > 0) target.hurt(damageSources().mobAttack(this), fixedDamage);
        else doHurtTarget(target);
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
    }

    private void snuffLight(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        BlockPos c = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -1, -4), c.offset(4, 4, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.LANTERN)) {
                level.destroyBlock(p.immutable(), true);
                return;
            }
        }
    }

    private void faceTarget(Player target) {
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        yaw = Mth.approachDegrees(getYRot(), yaw, 30.0F); // поворачивается, а не перескакивает
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    public boolean isSeenBy(Player player) {
        Vec3 to = getEyePosition().subtract(player.getEyePosition());
        return player.getViewVector(1.0F).dot(to.normalize()) > 0.55D && player.hasLineOfSight(this);
    }

    public void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4D, getZ(), 40, 0.4D, 0.9D, 0.4D, 0.01D);
        playSound(ModSounds.VANISH.get(), 1.0F, 1.0F);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (stage == WATCH && level() instanceof ServerLevel level && source.getEntity() != null) {
            vanish(level);
            return false;
        }
        if (stage == BEDSIDE && !level().isClientSide && source.getEntity() != null) startHunt();
        if (isHanging() && !level().isClientSide) drop(source.getEntity() instanceof Player p ? p : null);
        if (isHiding() && source.getEntity() instanceof Player p && !level().isClientSide) pounce(p);
        return super.hurt(source, amount * 0.5F);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.STEP.get(), isSecondForm() ? 0.8F : 0.25F, 0.85F + getRandom().nextFloat() * 0.3F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STEP.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.VANISH.get();
    }
}
