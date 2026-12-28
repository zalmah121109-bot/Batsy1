package ru.betsy;

import java.util.HashSet;
import java.util.List;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Бэтси: обгоревшая заводная летучая мышь. Поведение зависит от стадии. */
public class BetsyEntity extends Monster {
    public static final int WATCH = 1, STALK = 2, HUNT = 3, BEDSIDE = 4, PEEK = 5;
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
    // Лазание
    private List<Crawl.Spot> climbPath;
    private int climbAt, climbTicks, climbFails;
    private BlockPos climbGoal;
    // Полёт
    private List<BlockPos> flyPath;
    private int flyAt, swoopCooldown = 60;
    private boolean swoop;
    // Выглядывание
    private int peekSide, peekTicks, ducks;
    private Vec3 peekOut = Vec3.ZERO;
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
        // Сломанное в прошлый раз заменила чужими деталями
        int patches = Memory.patches(player);
        for (int i = 0; i < 3; i++) if ((patches >> i & 1) != 0 && part(i) == WHOLE) setPart(i, PATCHED);
    }

    /** Висит под потолком. Флаг «без гравитации» сам синхронизируется с клиентом. */
    public boolean isHanging() {
        return isNoGravity() && !isAggressive() && !isClimbing();
    }

    // ---- Повреждения
    public static final int EYE = 0, ARM_LEFT = 1, ARM_RIGHT = 2, SHELL = 3;
    public static final int WHOLE = 0, BROKEN = 1, PATCHED = 2;
    private static final int[] POWER = {1, 3, 9, 27};
    private final float[] wounds = new float[3];

    /** Состояние части. Хранится числом палочек в слоте ботинок: снаряжение игра сама передаёт клиенту. */
    public int part(int i) {
        ItemStack stack = getItemBySlot(EquipmentSlot.FEET);
        return stack.isEmpty() ? WHOLE : (stack.getCount() - 1) / POWER[i] % 3;
    }

    private void setPart(int i, int state) {
        ItemStack stack = getItemBySlot(EquipmentSlot.FEET);
        int code = (stack.isEmpty() ? 0 : stack.getCount() - 1) + (state - part(i)) * POWER[i];
        setItemSlot(EquipmentSlot.FEET, code == 0 ? ItemStack.EMPTY : new ItemStack(Items.STICK, code + 1));
        setDropChance(EquipmentSlot.FEET, 0.0F);
        int lost = armsLost();
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.43D * gait * (1.0D - 0.07D * lost));
        updateDamage();
    }

    private int armsLost() {
        return (part(ARM_LEFT) == BROKEN ? 1 : 0) + (part(ARM_RIGHT) == BROKEN ? 1 : 0);
    }

    /** С одной рукой бьёт на треть слабее, без рук только кусает. */
    private float strength() {
        return armsLost() == 0 ? 1.0F : armsLost() == 1 ? 0.65F : 0.35F;
    }

    private void updateDamage() {
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((isSecondForm() ? 13.0D : 12.0D) * strength());
    }

    /** Без глаза идёт только на звук. */
    public boolean isBlind() {
        return part(EYE) == BROKEN;
    }

    /** Ломает часть. Чинить её она будет уже к следующей встрече. */
    public void breakPart(ServerLevel level, int i) {
        if (part(i) == BROKEN || !isAlive()) return;
        setPart(i, BROKEN);
        if (victim != null && level.getPlayerByUUID(victim) instanceof ServerPlayer sp) Memory.patch(sp, i);
        Vec3 at = i == EYE ? partSpot(i) : partSpot(i).add(0.0D, 0.3D, 0.0D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 30, 0.15D, 0.15D, 0.15D, 0.5D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, 0.15D, 0.15D, 0.15D, 0.02D);
        playSound(i == EYE ? net.minecraft.sounds.SoundEvents.GLASS_BREAK : net.minecraft.sounds.SoundEvents.ANVIL_LAND, 1.2F, i == EYE ? 0.7F : 0.6F);
        playSound(ModSounds.SCREAM.get(), 1.3F, i == EYE ? 1.3F : 0.8F);
        stopClimb(level);
        if (stage == STALK || stage == HUNT && isHiding()) {
            setPose(Pose.STANDING);
            setShiftKeyDown(false);
            stage = HUNT;
            life = 40;
        }
        if (i != EYE) setNoGravity(false); // с одним крылом не летают
        stunned = i == EYE ? 45 : 30;
        if (i == EYE) {
            // Слышит только то, что было, и начинает искать заново
            silence = 21;
            heard = position();
        }
    }

    // ---- Остов: обшивка сорвана, механизм заедает
    /** Ниже этого здоровья в погоне с неё слетает обшивка. */
    private static final float TEAR_AT = 40.0F;
    private double gait = 1.0D;
    private int beat;

    public boolean isWreck() {
        return part(SHELL) == BROKEN;
    }

    /** Срывает обшивку. Дальше она хромает рывками, не летает и боится воды. */
    public void tearOpen(ServerLevel level) {
        if (isWreck() || !isAlive()) return;
        stopClimb(level);
        setNoGravity(false);
        setPose(Pose.STANDING);
        setShiftKeyDown(false);
        if (stage != HUNT) startHunt();
        setLeftHanded(false);
        setPart(SHELL, BROKEN);
        updateDamage();
        setHealth(Math.max(getHealth(), 50.0F));
        stunned = 45;
        life = 40;
        beat = 0;
        double y = getY() + 1.5D;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), y, getZ(), 90, 0.4D, 0.8D, 0.4D, 0.9D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), y, getZ(), 40, 0.5D, 0.9D, 0.5D, 0.04D);
        level.sendParticles(ParticleTypes.LAVA, getX(), y, getZ(), 14, 0.3D, 0.5D, 0.3D, 0.0D);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.NETHERITE_BLOCK.defaultBlockState()), getX(), y, getZ(), 120, 0.5D, 0.9D, 0.5D, 0.3D);
        playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_DAMAGE, 2.0F, 0.5F);
        playSound(ModSounds.MORPH.get(), 2.0F, 0.75F);
        playSound(ModSounds.SCREAM.get(), 1.8F, 0.6F);
    }

    /** Шестерни заедают: встаёт как вкопанная, потом дёргается вперёд быстрее обычного. */
    private void tickWreck(ServerLevel level) {
        beat++;
        int t = beat % 62;
        double now = t < 11 ? 0.12D : t < 40 ? 1.14D : 0.92D;
        if (now != gait) {
            gait = now;
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.43D * gait * (1.0D - 0.07D * armsLost()));
            if (t < 11) {
                playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.5F);
                playSound(ModSounds.TICKING.get(), 1.3F, 0.6F);
            }
        }
        if (t < 11) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.6D, getZ(), 4, 0.3D, 0.5D, 0.3D, 0.35D);
        // Теряет мелкие детали, по ним видно, где она прошла
        if (beat % 170 == 90) spawnAtLocation(new ItemStack(Items.IRON_NUGGET));
        // Вода заливает открытую печь
        if (isInWaterOrRain() && beat % 20 == 0) {
            boolean deep = isInWater();
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.6D, getZ(), deep ? 16 : 5, 0.3D, 0.5D, 0.3D, 0.04D);
            playSound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, deep ? 0.8F : 0.3F, 0.7F);
            if (deep) hurt(damageSources().drown(), 10.0F);
        }
    }

    public void repair() {
        setPart(SHELL, WHOLE);
        gait = 1.0D;
        for (int i = 0; i < 3; i++) {
            setPart(i, WHOLE);
            wounds[i] = 0.0F;
        }
    }

    /** Где сейчас находится часть, если смотреть грубо: позы разные, и руки с головой уезжают. */
    private Vec3 partSpot(int i) {
        double side, up, ahead;
        double speed = position().subtract(xo, yo, zo).horizontalDistance();
        if (isFlying()) {
            side = 1.0D; up = i == EYE ? 2.6D : 2.0D; ahead = i == EYE ? 0.4D : 0.1D;
        } else if (isHanging()) {
            side = 0.5D; up = i == EYE ? 0.7D : 1.4D; ahead = 0.2D;
        } else if (isHiding()) {
            side = 0.5D; up = i == EYE ? 1.9D : 1.1D; ahead = i == EYE ? 0.7D : 0.4D;
        } else if (isAggressive() && speed > 0.12D) {
            side = 0.55D; up = i == EYE ? 1.6D : 0.9D; ahead = i == EYE ? 1.0D : 0.6D;
        } else {
            side = 0.5D; up = i == EYE ? isSecondForm() ? 2.9D : 2.6D : isAggressive() ? 1.8D : 1.5D; ahead = i == EYE ? 0.25D : isAggressive() ? 0.5D : 0.0D;
        }
        side *= i == EYE ? 0.0D : i == ARM_LEFT ? 1.0D : -1.0D;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        // Левая рука слева от неё самой
        return position().add(fx * ahead + fz * side, up, fz * ahead - fx * side);
    }

    /** Решает, в какую часть пришёлся удар, и копит урон. */
    private void wound(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() == null || source.getDirectEntity() == null) return;
        boolean melee = source.getDirectEntity() == source.getEntity();
        Vec3 from, ray;
        if (melee) {
            from = source.getEntity().getEyePosition();
            ray = source.getEntity().getViewVector(1.0F);
        } else {
            Vec3 v = source.getDirectEntity().getDeltaMovement();
            ray = v.lengthSqr() > 0.01D ? v.normalize() : source.getDirectEntity().getViewVector(1.0F);
            from = source.getDirectEntity().position().subtract(ray.scale(2.0D));
        }
        int best = -1;
        double near = 1.0D;
        for (int i = 0; i < 3; i++) {
            if (part(i) == BROKEN) continue;
            Vec3 to = partSpot(i).subtract(from);
            double off = to.subtract(ray.scale(Math.max(0.0D, to.dot(ray)))).length() / (i == EYE ? 0.5D : 0.45D);
            if (off < near) {
                near = off;
                best = i;
            }
        }
        if (best < 0) return;
        if (best == EYE) {
            // В глаз можно попасть только спереди
            float yaw = yHeadRot * Mth.DEG_TO_RAD;
            if (ray.x * -Mth.sin(yaw) + ray.z * Mth.cos(yaw) > 0.2D) return;
        }
        wounds[best] += amount;
        float limit = (best == EYE ? 16.0F : 26.0F) * (part(best) == PATCHED ? 0.65F : 1.0F);
        Vec3 at = partSpot(best);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, 0.1D, 0.1D, 0.1D, 0.25D);
        playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_HURT, 0.7F, wounds[best] > limit * 0.5F ? 0.7F : 1.2F);
        if (wounds[best] >= limit) breakPart(level, best);
    }

    // Позы игры сами синхронизируются с клиентом, а у мобов ни на что не влияют. Берём свободные
    private static final Pose ON_WALL = Pose.DIGGING, ON_CEILING = Pose.EMERGING, ON_FLOOR = Pose.SNIFFING;
    private static final Pose PEEK_RIGHT = Pose.CROAKING, PEEK_LEFT = Pose.USING_TONGUE, TUCKED = Pose.SITTING, OWL = Pose.ROARING;

    /** Ползёт по стене, потолку или перебирается через край. */
    public boolean isClimbing() {
        Pose pose = getPose();
        return pose == ON_WALL || pose == ON_CEILING || pose == ON_FLOOR;
    }

    /** Куда выглядывает: 1 вправо, -1 влево, 0 не выглядывает. */
    public int peeking() {
        return getPose() == PEEK_RIGHT ? 1 : getPose() == PEEK_LEFT ? -1 : 0;
    }

    /** Спряталась за углом: уши сложены, лапы прижаты. */
    public boolean isTucked() {
        return getPose() == TUCKED;
    }

    /** Корпус не доворачивается вслед за головой. */
    private boolean bodyLocked() {
        return isClimbing() || peeking() != 0 || getPose() == OWL;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (bodyLocked()) yBodyRot = getYRot();
                else super.clientTick();
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return bodyLocked() ? 180 : super.getMaxHeadYRot();
    }

    @Override
    public int getMaxHeadXRot() {
        return isClimbing() ? 90 : super.getMaxHeadXRot();
    }

    // На стене и потолке прижата к поверхности: и глаза, и место для удара у той же клетки
    @Override
    protected AABB makeBoundingBox() {
        if (!isClimbing()) return super.makeBoundingBox();
        return new AABB(getX() - 0.7D, getY() - 0.2D, getZ() - 0.7D, getX() + 0.7D, getY() + 1.2D, getZ() + 0.7D);
    }

    @Override
    public double getEyeY() {
        return isClimbing() ? getY() + 0.5D : super.getEyeY();
    }

    @Override
    public boolean isInWall() {
        return !isClimbing() && super.isInWall();
    }

    @Override
    public void calculateEntityAnimation(boolean vertical) {
        super.calculateEntityAnimation(vertical || isClimbing());
    }

    /** Болотная форма для погони. Используется готовый флаг моба «левша», он сам передаётся клиенту. */
    public boolean isSecondForm() {
        return isLeftHanded() && !isWreck();
    }

    private void transform(ServerLevel level) {
        if (isSecondForm() || isWreck()) return;
        setLeftHanded(true);
        // Болотная бьёт чуть сильнее
        updateDamage();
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
        return isNoGravity() && isAggressive() && !isClimbing();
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
    public static final int POSE_HANG = 0, POSE_HIDE = 1, POSE_AIR = 2, POSE_FLAP = 3, POSE_ANGRY = 4, POSE_SPEED = 5, POSE_FORM = 6, POSE_SLOPE = 7, POSE_CLIMB = 8, POSE_PEEK = 9, POSE_TUCK = 10;
    private final float[] poseNow = new float[11];
    private final float[] poseOld = new float[11];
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
        boolean leaping = !isClimbing() && deadTicks == 0 && (airTicks > 8 || airTicks > 0 && dy > 0.2D);
        float[] goal = {
            isHanging() ? 1.0F : 0.0F,
            isHiding() ? 1.0F : 0.0F,
            flying || isAggressive() && (leaping || isInWater()) ? 1.0F : 0.0F,
            flying ? 1.0F : 0.0F,
            isAggressive() ? 1.0F : 0.0F,
            (float) Math.min(1.0D, Math.sqrt(dx * dx + dz * dz) / 0.3D),
            isSecondForm() ? 1.0F : 0.0F,
            flying || leaping || isClimbing() ? 0.0F : (float) Mth.clamp(dy / 0.35D, -1.0D, 1.0D),
            isClimbing() ? 1.0F : 0.0F,
            peeking(),
            isTucked() ? 1.0F : 0.0F
        };
        for (int i = 0; i < goal.length; i++) {
            // Только что появилась: сразу в нужной позе, без перехода
            poseNow[i] = tickCount < 3 ? goal[i] : poseNow[i] + (goal[i] - poseNow[i]) * (i == POSE_SPEED ? 0.15F : i == POSE_FORM ? 0.12F : i == POSE_AIR || i == POSE_SLOPE ? 0.2F : i == POSE_TUCK ? (goal[i] > 0.0F ? 0.45F : 0.08F) : i == POSE_PEEK ? (goal[i] == 0.0F ? 0.4F : 0.09F) : 0.3F);
            if (Math.abs(goal[i] - poseNow[i]) < 0.01F) poseNow[i] = goal[i];
        }
        visualYaw = tickCount < 3 ? yBodyRot : visualYaw + Mth.wrapDegrees(yBodyRot - visualYaw) * 0.35F;
        turnNow = Mth.clamp(Mth.wrapDegrees(visualYaw - yBodyRot), -110.0F, 110.0F);
        tickSurface(dx, dy, dz);
        tickEye();
        tickParts();
    }

    // Как лежит корпус в мире: плавно перетекает с пола на стену и на потолок
    private final Quaternionf surfaceNow = new Quaternionf(), surfaceOld = new Quaternionf();
    private boolean onSurface;
    private Vector3f crawlDir = new Vector3f(0, 1, 0);

    private static Quaternionf basis(Vector3f forward, Vector3f up) {
        Vector3f z = new Vector3f(forward).negate(), x = new Vector3f(up).cross(z);
        return new Matrix3f(x, new Vector3f(up), z).getNormalizedRotation(new Quaternionf());
    }

    private void tickSurface(double dx, double dy, double dz) {
        surfaceOld.set(surfaceNow);
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        Vector3f ahead = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)), up = new Vector3f(0, 1, 0);
        Quaternionf goal;
        if (isClimbing()) {
            onSurface = true;
            Direction wall = Direction.fromYRot(getYRot());
            if (getPose() == ON_WALL) up.set(-wall.getStepX(), 0, -wall.getStepZ());
            else if (getPose() == ON_CEILING) up.set(0, -1, 0);
            Vector3f move = new Vector3f((float) dx, (float) dy, (float) dz);
            if (move.length() > 0.03F) crawlDir.lerp(move.normalize(), 0.5F);
            Vector3f f = new Vector3f(crawlDir).sub(new Vector3f(up).mul(crawlDir.dot(up)));
            if (f.length() < 0.2F) f = getPose() == ON_WALL ? new Vector3f(0, 1, 0) : ahead;
            goal = basis(f.normalize(), up);
        } else {
            goal = basis(ahead, up);
            crawlDir.set(ahead);
        }
        if (!onSurface || tickCount < 3) {
            surfaceNow.set(goal);
            surfaceOld.set(goal);
            return;
        }
        surfaceNow.slerp(goal, 0.32F);
        if (!isClimbing() && Math.abs(surfaceNow.dot(goal)) > 0.9995F) onSurface = false;
    }

    /** Поворот корпуса относительно обычной стойки или null, если стоит на полу. */
    public Quaternionf surface(float partial) {
        return onSurface ? new Quaternionf(surfaceOld).slerp(surfaceNow, partial) : null;
    }

    // Живой зрачок: бежит впереди головы, дрожит и сужается
    private final float[] eyeNow = {0, 0, 1}, eyeOld = {0, 0, 1};
    private float dartX, dartY;

    private void tickEye() {
        System.arraycopy(eyeNow, 0, eyeOld, 0, 3);
        if (getRandom().nextInt(16) == 0) {
            boolean glance = getRandom().nextInt(5) == 0;
            dartX = (getRandom().nextFloat() - 0.5F) * (glance ? 1.8F : 0.35F);
            dartY = (getRandom().nextFloat() - 0.5F) * (glance ? 1.0F : 0.3F);
        }
        float x = dartX, y = dartY;
        Player who = level().getNearestPlayer(this, 40.0D);
        if (who != null) {
            Vec3 to = who.getEyePosition().subtract(getEyePosition());
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, pitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
            x -= Mth.clamp(Mth.wrapDegrees(yaw - yHeadRot) / 28.0F, -1.0F, 1.0F);
            y += Mth.clamp((pitch - getXRot()) / 28.0F, -1.0F, 1.0F);
        }
        float light = level().getMaxLocalRawBrightness(blockPosition()) / 15.0F;
        float size = isAggressive() ? 0.6F : who != null && who.distanceTo(this) < 7 ? 1.5F : 1.35F - 0.6F * light;
        eyeNow[0] += (Mth.clamp(x, -1, 1) - eyeNow[0]) * 0.6F;
        eyeNow[1] += (Mth.clamp(y, -1, 1) - eyeNow[1]) * 0.6F;
        eyeNow[2] += (size - eyeNow[2]) * 0.18F;
    }

    // Когда и где отвалилась часть: рука падает на том месте, где её отбили
    private final int[] seenPart = new int[3], brokeAt = {-1000, -1000, -1000};
    private final Vec3[] brokePos = new Vec3[3];
    private final float[] brokeYaw = new float[3];

    private void tickParts() {
        for (int i = 0; i < 3; i++) {
            int now = part(i);
            if (now == BROKEN && seenPart[i] != BROKEN && tickCount > 5) {
                brokeAt[i] = tickCount;
                brokePos[i] = position();
                brokeYaw[i] = yBodyRot;
            }
            seenPart[i] = now;
            if (now == BROKEN && deadTicks == 0 && getRandom().nextInt(i == EYE ? 25 : 12) == 0) {
                Vec3 at = partSpot(i).add(0.0D, i == EYE ? 0.0D : 0.35D, 0.0D);
                level().addParticle(i == EYE ? ParticleTypes.SMOKE : ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 0.0D, 0.05D, 0.0D);
            }
        }
    }

    /** Сколько тиков назад отбили часть. */
    public float sinceBroken(int i, float partial) {
        return tickCount - brokeAt[i] + partial;
    }

    public Vec3 brokePos(int i) {
        return brokePos[i];
    }

    public float brokeYaw(int i) {
        return brokeYaw[i];
    }

    /** 0 и 1 это сдвиг зрачка от -1 до 1, 2 это его размер. */
    public float eye(int i, float partial) {
        return Mth.lerp(partial, eyeOld[i], eyeNow[i]);
    }

    // Смерть: завод кончается, и она разваливается по частям
    private int deadTicks;
    public static final int DEATH_TIME = 96;

    public float dying(float partial) {
        return deadTicks == 0 ? 0.0F : deadTicks - 1 + partial;
    }

    /** Глаз мигает и гаснет. */
    public boolean eyeLit() {
        return deadTicks < 14 || deadTicks < 66 && (deadTicks * 7 + deadTicks / 3) % 5 < 2;
    }

    @Override
    protected void tickDeath() {
        deadTicks++;
        if (!(level() instanceof ServerLevel level)) return;
        if (deadTicks == 1) {
            setNoGravity(false);
            noPhysics = false;
            playSound(ModSounds.MORPH.get(), 1.6F, 0.7F);
        }
        if (deadTicks < 26 && deadTicks % 5 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.7D, getZ(), 8, 0.35D, 0.6D, 0.35D, 0.3D);
            playSound(ModSounds.TICKING.get(), 1.2F, 1.6F - deadTicks * 0.04F);
        }
        // Колени, правая рука, голова, левая рука, туловище
        if (deadTicks == 26 || deadTicks == 41 || deadTicks == 53 || deadTicks == 61 || deadTicks == 74) {
            playSound(ModSounds.STEP.get(), 1.6F, deadTicks == 53 ? 1.2F : 0.7F);
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.3D, getZ(), 14, 0.6D, 0.1D, 0.6D, 0.02D);
        }
        if (deadTicks == 66) playSound(ModSounds.BREATH.get(), 1.0F, 0.55F);
        if (deadTicks >= DEATH_TIME) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.4D, getZ(), 40, 0.8D, 0.2D, 0.8D, 0.01D);
            remove(RemovalReason.KILLED);
        }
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
        if (level().isClientSide && !isHiding() && !isHanging() && peeking() == 0 && !isTucked() && getRandom().nextInt(4) == 0) {
            double x = getRandomX(0.5D), y = getY() + 0.8D + getRandom().nextDouble() * 1.8D, z = getRandomZ(0.5D);
            level().addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.03D, 0.0D);
            if (isAggressive()) level().addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0D, 0.02D, 0.0D);
            if (isWreck()) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, getRandom().nextGaussian() * 0.12D, 0.12D, getRandom().nextGaussian() * 0.12D);
                if (getRandom().nextInt(3) == 0) level().addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.4D, z, 0.0D, 0.05D, 0.0D);
            }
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
        if (swoopCooldown > 0) swoopCooldown--;

        Player target = findVictim(level);
        if (target == null || !target.isAlive() || target.isSpectator() || distanceTo(target) > 80) {
            if (life > 20) vanish(level);
            return;
        }
        if (isWreck()) tickWreck(level);
        if (isHanging()) {
            if (!tickSun(level)) tickHang(level, target);
            return;
        }
        if (life > (stage == WATCH ? 800 : stage == STALK ? 1800 : 2400)) {
            vanish(level);
            return;
        }
        if (isBlind() && stage == HUNT && heard != null) getLookControl().setLookAt(heard.x + Mth.sin(life * 0.13F) * 3.0D, heard.y + 1.2D, heard.z + Mth.cos(life * 0.17F) * 3.0D);
        else getLookControl().setLookAt(target, 60.0F, 60.0F);

        if (stage == BEDSIDE) {
            tickBedside(level, target);
            return;
        }
        if (tickSun(level)) return;
        if (stage == PEEK) {
            tickPeek(level, target);
            return;
        }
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
            stopClimb(level);
            setPose(Pose.STANDING);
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
            setDeltaMovement(0, isClimbing() ? 0 : getDeltaMovement().y, 0);
            if (isClimbing()) {
                // Замирает прямо на потолке, поворачивается только голова
            } else if (getPose() == OWL || distanceTo(target) > 4 && getRandom().nextInt(40) == 0) {
                turnLikeOwl(target);
            } else {
                faceTarget(target);
            }
            // Под долгим взглядом отступает
            if (++seenTicks > 160) vanish(level);
            return;
        }
        if (getPose() == OWL) setPose(Pose.STANDING);
        if (isClimbing()) {
            tickCeiling(level, target);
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
            stopClimb(level);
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
        ItemEntity toy = isFlying() || isClimbing() ? null : lure(level, target);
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
        if (silence > 40 && life % 100 == 0 && !isBlind()) {
            // Эхолокация находит и неподвижного игрока, если между ними нет стены
            playSound(ModSounds.ECHO.get(), 2.0F, 1.0F);
            // Кто часто замирает, того ищет дальше и дольше
            if (distanceTo(target) < 10 + 3 * knows(target, Memory.QUIET) && hasLineOfSight(target)) {
                heard = target.position();
                silence = 0;
            }
        }
        if (silence > (isBlind() ? 170 : 260) + 60 * knows(target, Memory.QUIET)) {
            learn(target, Memory.QUIET);
            vanish(level);
            return;
        }
        if (isFlying()) {
            tickFly(level, target);
            return;
        }
        if (isClimbing()) {
            tickClimb(level, target);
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
            boolean fly = canFlyTo(level, target);
            if ((!fly || getRandom().nextBoolean()) && startClimb(level, target)) {
                learn(target, Memory.HIGH);
            } else if (fly) {
                learn(target, Memory.HIGH);
                takeOff(false);
            } else {
                learn(target, Memory.SHELTER);
                startAmbush(level, target);
            }
            return;
        }
        // Далёкую жертву на открытом месте догоняет по воздуху
        if (swoopCooldown == 0 && !isWreck() && armsLost() == 0 && silence < 30 && onGround() && distanceTo(target) > 17 && distanceTo(target) < 48
                && level.canSeeSky(blockPosition().above(2)) && level.canSeeSky(target.blockPosition().above()) && hasLineOfSight(target)) {
            swoopCooldown = 260;
            flyPath = null;
            takeOff(true);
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

    private void takeOff(boolean swooping) {
        swoop = swooping;
        flyTicks = 0;
        flyAt = 0;
        getNavigation().stop();
        setNoGravity(true);
        setDeltaMovement(getDeltaMovement().add(0.0D, 0.35D, 0.0D));
        playSound(ModSounds.FLAP.get(), 2.0F, 0.8F);
    }

    /** Игрок выше, и к нему есть путь по воздуху: прямой или в обход веток и крыш. */
    private boolean canFlyTo(ServerLevel level, Player target) {
        flyPath = null;
        if (target.getY() - getY() < 1.4D || armsLost() > 0 || isWreck()) return false;
        if (hasLineOfSight(target)) return true;
        flyPath = Crawl.fly(level, blockPosition(), target.blockPosition());
        return flyPath != null;
    }

    private void tickFly(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        flyTicks++;
        if (flyTicks % 14 == 0) playSound(ModSounds.FLAP.get(), 1.5F, 1.1F);

        boolean sees = hasLineOfSight(target);
        double flat = target.position().subtract(position()).horizontalDistance();
        Vec3 goal = heard.add(0.0D, 0.4D, 0.0D);
        if (swoop && flat > 7) {
            goal = heard.add(0.0D, 4.5D, 0.0D); // идёт высоко, потом падает сверху
        } else if (!sees) {
            if (flyPath == null && flyTicks % 20 == 10) {
                flyPath = Crawl.fly(level, blockPosition(), BlockPos.containing(heard));
                flyAt = 0;
            }
            if (flyPath != null) {
                while (flyAt < flyPath.size() && Vec3.atBottomCenterOf(flyPath.get(flyAt)).distanceToSqr(position()) < 1.2D) flyAt++;
                if (flyAt < flyPath.size()) goal = Vec3.atBottomCenterOf(flyPath.get(flyAt));
                else flyPath = null;
            } else {
                goal = getY() < heard.y + 3.0D ? new Vec3(getX(), heard.y + 4.0D, getZ()) : heard.add(0.0D, 3.0D, 0.0D);
            }
        }
        Vec3 to = goal.subtract(position());
        double power = swoop ? 0.13D : flyPath != null && !sees ? 0.06D : 0.09D;
        Vec3 push = to.lengthSqr() > 0.2D ? to.normalize().scale(power) : Vec3.ZERO;
        if (horizontalCollision) push = push.add(0.0D, 0.12D, 0.0D);
        setDeltaMovement(getDeltaMovement().scale(0.8D).add(push));
        hasImpulse = true;

        if (inReach(target)) strike(level, target, 0.0F);

        boolean floor = !level.getBlockState(blockPosition().below()).getCollisionShape(level, blockPosition().below()).isEmpty();
        if (flyTicks > 20 && floor && Math.abs(target.getY() - getY()) < 1.5D) {
            setNoGravity(false); // сел на ту же площадку и бежит дальше
        } else if (swoop && flyTicks > 160) {
            setNoGravity(false);
        } else if (flyTicks > 500) {
            setNoGravity(false);
            startAmbush(level, target);
        }
    }

    // ---- Стены и потолок

    /** Ползёт к игроку по поверхностям. false, если дороги нет. */
    private boolean startClimb(ServerLevel level, Player target) {
        if (armsLost() == 2) return false; // нечем держаться
        BlockPos goal = target.blockPosition();
        List<Crawl.Spot> path = Crawl.path(level, Crawl.start(level, blockPosition()), goal, s -> s.pos().distSqr(goal) <= 2.1D, false, 30);
        if (path == null) return false;
        climb(path, goal);
        return true;
    }

    private void climb(List<Crawl.Spot> path, BlockPos goal) {
        climbPath = Crawl.smooth(path);
        climbAt = 0;
        climbGoal = goal;
        if (!isClimbing()) {
            climbTicks = 0;
            climbFails = 0;
            cling(climbPath.get(0).face());
        }
        getNavigation().stop();
    }

    /** Сразу появляется на потолке и крадётся к месту над игроком. */
    public void crawl(ServerPlayer player, List<Crawl.Spot> path, BlockPos goal) {
        setup(player, STALK);
        climb(path, goal);
    }

    private void cling(Direction face) {
        noPhysics = true;
        setNoGravity(true);
        Pose pose = face == Direction.DOWN ? ON_FLOOR : face == Direction.UP ? ON_CEILING : ON_WALL;
        if (getPose() != pose) setPose(pose);
        if (face.getAxis().isHorizontal()) setYRot(face.toYRot());
    }

    /** Отцепляется: на полу встаёт, со стены или потолка спрыгивает. */
    private void stopClimb(ServerLevel level) {
        if (!isClimbing()) return;
        boolean ceiling = getPose() == ON_CEILING;
        climbPath = null;
        noPhysics = false;
        setNoGravity(false);
        setPose(Pose.STANDING);
        // Полный рост под потолком не помещается: опускается ниже
        Vec3 at = position();
        for (double y : ceiling ? new double[]{-1.95D, -1.0D, 0.0D} : new double[]{0.0D, -1.0D, -1.95D, 0.5D}) {
            setPos(at.x, at.y + y, at.z);
            if (level.noCollision(this)) return;
        }
        setPos(at.x, at.y, at.z);
    }

    /** Двигается по пути. true, когда дошла до конца. */
    private boolean crawlAlong(double speed) {
        setDeltaMovement(Vec3.ZERO);
        Vec3 at = position(), was = at;
        while (speed > 0 && climbAt < climbPath.size()) {
            Crawl.Spot next = climbPath.get(climbAt);
            Vec3 to = next.point().subtract(at);
            double length = to.length();
            cling(next.face());
            if (length <= speed) {
                at = next.point();
                climbAt++;
                speed -= length;
            } else {
                at = at.add(to.scale(speed / length));
                speed = 0;
            }
        }
        setPos(at.x, at.y, at.z);
        Vec3 step = at.subtract(was);
        if (getPose() != ON_WALL && step.horizontalDistance() > 0.02D) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(step.z, step.x) * Mth.RAD_TO_DEG) - 90.0F, 40.0F));
        }
        yBodyRot = getYRot();
        return climbAt >= climbPath.size();
    }

    private void tickClimb(ServerLevel level, Player target) {
        climbTicks++;
        getNavigation().stop();
        if (inReach(target)) strike(level, target, 0.0F);
        BlockPos now = target.blockPosition();
        if (climbTicks % 15 == 0 && now.distSqr(climbGoal) > 3.0D && !startClimb(level, target) && ++climbFails > 3) {
            stopClimb(level);
            return;
        }
        if (climbTicks % 4 == 0) playSound(ModSounds.STEP.get(), 0.9F, 1.1F + getRandom().nextFloat() * 0.3F);
        boolean end = crawlAlong(0.36D);
        // На ровном месте снова бежит
        boolean floor = getPose() == ON_FLOOR && climbTicks > 10 && climbTicks % 5 == 0;
        if (end || climbTicks > 600 || floor && isFree(level, blockPosition().above()) && isFree(level, blockPosition().above(2)) && canWalkTo(groundUnder(level, target))) stopClimb(level);
    }

    /** Крадётся по потолку, пока не смотрят, и падает на голову. */
    private void tickCeiling(ServerLevel level, Player target) {
        climbTicks++;
        BlockPos over = Director.ceilingOver(level, target.blockPosition());
        if (climbTicks % 20 == 0 && over != null && over.distSqr(climbGoal) > 2.0D) {
            BlockPos goal = over;
            List<Crawl.Spot> path = Crawl.path(level, Crawl.start(level, blockPosition()), goal, s -> s.face() == Direction.UP && s.pos().distSqr(goal) <= 1.1D, true, 30);
            if (path != null) climb(path, goal);
        }
        if (climbTicks % 9 == 0) playSound(ModSounds.STEP.get(), 0.18F, 1.5F);
        if (climbTicks % 130 == 60) playSound(ModSounds.BREATH.get(), 0.4F, 0.8F);
        if (!crawlAlong(0.15D)) return;
        double flat = target.position().subtract(position()).horizontalDistance();
        if (flat > 2.2D && climbTicks < 900) return;
        stopClimb(level);
        playSound(ModSounds.SCREAM.get(), 1.0F, 1.0F);
        setDeltaMovement(0.0D, -0.6D, 0.0D);
    }

    // ---- Голова и углы

    /** Корпус медленно отворачивается, а голова остаётся направленной на игрока. */
    private void turnLikeOwl(Player target) {
        if (getPose() != OWL) {
            setPose(OWL);
            playSound(ModSounds.TICKING.get(), 0.9F, 0.5F);
        }
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        float to = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(getYRot(), to + 179.0F, 7.0F));
        yBodyRot = getYRot();
        yHeadRot = to;
    }

    /** Встаёт за углом. side: 1 выглядывает вправо от себя, -1 влево. */
    public void peek(ServerPlayer player, int side, Vec3 out) {
        setup(player, PEEK);
        peekSide = side;
        peekOut = out;
        peekTicks = -25;
        setPose(TUCKED);
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        setYRot((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F);
        yBodyRot = yHeadRot = getYRot();
    }

    /** Видна ли игроку точка сбоку от неё, в сторону края. */
    private boolean shows(ServerLevel level, Player target, double side) {
        for (double y : new double[]{0.8D, 2.4D}) {
            if (level.clip(new ClipContext(target.getEyePosition(), position().add(peekOut.scale(side)).add(0.0D, y, 0.0D), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private void tickPeek(ServerLevel level, Player target) {
        getNavigation().stop();
        faceTarget(target);
        boolean out = peeking() != 0;
        // Обошли угол: прятаться больше негде
        Vec3 chest = position().add(0.0D, 1.5D, 0.0D);
        boolean found = level.clip(new ClipContext(target.getEyePosition(), chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
        if (found && ++seenTicks > 6 || distanceTo(target) < 3.5F) {
            setPose(Pose.STANDING);
            if (target instanceof ServerPlayer sp && Director.stage(sp) >= 3 && getRandom().nextInt(3) == 0) startHunt();
            else vanish(level);
            return;
        }
        peekTicks++;
        if (!out) {
            // Игрок сместился: подвигается вдоль стены, чтобы не торчать и чтобы было откуда выглянуть
            Vec3 to = target.getEyePosition().subtract(position()).multiply(1, 0, 1).normalize();
            peekOut = new Vec3(-to.z * peekSide, 0, to.x * peekSide);
            double shift = shows(level, target, 0.6D) ? -0.07D : !shows(level, target, 1.0D) ? 0.05D : 0.0D;
            Vec3 step = peekOut.scale(shift);
            if (shift != 0 && level.noCollision(this, getBoundingBox().move(step))) setPos(getX() + step.x, getY(), getZ() + step.z);
            if (peekTicks < 0 || shift < 0) return;
            if (ducks >= 3 || life > 1200) {
                // Просто больше не выглянет
                playSound(ModSounds.BREATH.get(), 0.4F, 0.7F);
                discard();
                return;
            }
            setPose(peekSide > 0 ? PEEK_RIGHT : PEEK_LEFT);
            peekTicks = 0;
            playSound(ModSounds.STEP.get(), 0.15F, 1.7F);
            return;
        }
        Vec3 face = position().add(peekOut).add(0.0D, 2.1D, 0.0D);
        boolean seen = target.getViewVector(1.0F).dot(face.subtract(target.getEyePosition()).normalize()) > 0.9D;
        if (seen && peekTicks < 1000) peekTicks = Math.max(peekTicks, 1000); // заметили: ещё миг смотрит в ответ
        if (peekTicks > 1022 || !seen && peekTicks > 160 && peekTicks < 1000) {
            setPose(TUCKED);
            ducks++;
            peekTicks = -30 - getRandom().nextInt(50);
            playSound(ModSounds.TICKING.get(), 0.35F, 1.5F);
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
        if (ambushTicks % 60 == 0 && (canFlyTo(level, target) || climbable(level, target))) {
            pounce(target);
            blockedChecks = 3;
        } else if (onGround() && canWalkTo(target.blockPosition()) && (distanceTo(target) < 12 || ambushTicks > 600)) {
            pounce(target);
        }
    }

    private boolean climbable(ServerLevel level, Player target) {
        if (armsLost() == 2) return false;
        BlockPos goal = target.blockPosition();
        return Crawl.path(level, Crawl.start(level, blockPosition()), goal, s -> s.pos().distSqr(goal) <= 2.1D, false, 30) != null;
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
        double range = isBlind() ? 1.6D : 3.0D;
        if (moved > 0.02D && !target.isShiftKeyDown()) range = target.isSprinting() ? 40.0D : isBlind() ? 14.0D : 22.0D;
        return distanceTo(target) < range;
    }

    /** На спуске не парит над ступеньками, а прижимается к земле и не теряет скорости. */
    private void keepPace() {
        if (onGround() || isInWater() || leapTicks > 0) return;
        Vec3 v = getDeltaMovement();
        double speed = v.horizontalDistance();
        if (speed < 0.05D || horizontalCollision) return;
        double k = Math.max(1.0D, (0.36D - 0.05D * armsLost()) / speed);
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
        if (leapCooldown > 0 || armsLost() > 0 || silence > 5 || !onGround() || dist < 6 || dist > 12 || Math.abs(target.getY() - getY()) > 1.1D || !hasLineOfSight(target)) return;
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(to.x * 1.05D, 0.34D, to.z * 1.05D);
        hasImpulse = true;
        leapTicks = 16;
        leapCooldown = isSecondForm() ? 70 : 100;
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
        if (fixedDamage > 0) target.hurt(damageSources().mobAttack(this), fixedDamage * strength());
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
        if (isClimbing() && level() instanceof ServerLevel level && source.getEntity() != null) {
            stopClimb(level); // удар сбивает со стены
            swoopCooldown = 60;
        }
        if (stage == PEEK && level() instanceof ServerLevel level && source.getEntity() != null) {
            setPose(Pose.STANDING);
            startHunt();
        }
        if (isHanging() && !level().isClientSide) drop(source.getEntity() instanceof Player p ? p : null);
        if (isHiding() && source.getEntity() instanceof Player p && !level().isClientSide) pounce(p);
        boolean hit = super.hurt(source, amount * 0.5F);
        if (hit && level() instanceof ServerLevel level && isAlive()) {
            wound(level, source, amount);
            if (stage == HUNT && !isWreck() && !isHiding() && getHealth() <= TEAR_AT) tearOpen(level);
        }
        return hit;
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
