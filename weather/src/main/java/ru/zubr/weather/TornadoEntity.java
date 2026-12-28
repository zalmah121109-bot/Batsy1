package ru.zubr.weather;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLEnvironment;
import ru.zubr.weather.client.WeatherClient;

/** Смерч: идёт по земле, затягивает и подбрасывает, срывает листву и траву. С модом на разрушения разбирает дома. */
public class TornadoEntity extends Entity {
    public static final double RADIUS = 15.0D, LIFT = 9.0D;
    private static final int LIFE = 1300;
    private double heading;

    public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void aim(Vec3 point) {
        heading = Math.atan2(point.z - getZ(), point.x - getX());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (FMLEnvironment.dist.isClient()) WeatherClient.tornado(this);
            pullLocal();
            for (FallingBlockEntity b : level().getEntitiesOfClass(FallingBlockEntity.class, getBoundingBox().inflate(RADIUS, LIFT * 3.0D, RADIUS))) pull(b);
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount > LIFE) {
            discard();
            return;
        }
        heading += (random.nextDouble() - 0.5D) * 0.10D;
        double x = getX() + Math.cos(heading) * 0.16D, z = getZ() + Math.sin(heading) * 0.16D;
        BlockPos next = BlockPos.containing(x, getY(), z);
        if (!level.isLoaded(next)) {
            discard();
            return;
        }
        double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, next.getX(), next.getZ());
        setPos(x, getY() + (ground - getY()) * 0.12D, z);

        for (Entity e : level.getEntities(this, getBoundingBox().inflate(RADIUS, LIFT * 3.0D, RADIUS), TornadoEntity::light)) {
            // Игрока двигает его собственная игра, иначе движение дёргается
            if (!(e instanceof Player)) pull(e);
            else if (e.getY() - getY() < LIFT + 2.0D && flat(e) < RADIUS) e.fallDistance = Math.min(e.fallDistance, 7.0F);
        }
        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) strip(level);
    }

    private static boolean light(Entity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof TornadoEntity) && !(e instanceof LivingEntity l && l.isDeadOrDying()) && e.isPushable() | e instanceof net.minecraft.world.entity.item.ItemEntity | e instanceof FallingBlockEntity;
    }

    private double flat(Entity e) {
        return Math.hypot(e.getX() - getX(), e.getZ() - getZ());
    }

    private void pullLocal() {
        for (Player p : level().players()) {
            if (p.isLocalPlayer() && !p.isSpectator() && !p.getAbilities().flying && p.getBoundingBox().intersects(getBoundingBox().inflate(RADIUS, LIFT, RADIUS))) pull(p);
        }
    }

    /** Тянет внутрь, закручивает и поднимает. Чем ближе к центру, тем сильнее. */
    private void pull(Entity e) {
        double dx = getX() - e.getX(), dz = getZ() - e.getZ(), d = Math.max(0.6D, Math.hypot(dx, dz));
        if (d > RADIUS) return;
        double k = 1.0D - d / RADIUS, in = 0.05D + 0.09D * k, spin = 0.11D * k;
        double up = e.getY() - getY() < (e instanceof FallingBlockEntity ? LIFT * 2.4D : LIFT) ? 0.17D * k : 0.0D;
        Vec3 v = e.getDeltaMovement().add(dx / d * in - dz / d * spin, up, dz / d * in + dx / d * spin);
        double h = Math.hypot(v.x, v.z), most = 0.85D;
        if (h > most) v = new Vec3(v.x / h * most, v.y, v.z / h * most);
        e.setDeltaMovement(v.x, Math.min(v.y, 0.65D), v.z);
        e.hasImpulse = true;
    }

    private void strip(ServerLevel level) {
        if (RuinsLink.here()) {
            // Обдирает снаружи: берёт только то, чему есть куда вылететь
            int torn = 0;
            for (int i = 0; i < 90 && torn < 5; i++) {
                double a = random.nextDouble() * Math.PI * 2.0D, d = Math.sqrt(random.nextDouble()) * 7.5D;
                BlockPos p = BlockPos.containing(getX() + Math.cos(a) * d, getY() + random.nextInt(20) - 1, getZ() + Math.sin(a) * d);
                boolean free = false;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) free |= level.getBlockState(p.relative(dir)).isAir();
                if (free && RuinsLink.rip(level, p, new Vec3(-Math.sin(a) * 0.35D, 0.45D + random.nextDouble() * 0.3D, Math.cos(a) * 0.35D), (float) (1.15D - d * 0.07D))) torn++;
            }
        }
        for (int i = 0; i < 5; i++) {
            BlockPos pos = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(12) - 1, random.nextInt(9) - 4);
            BlockState s = level.getBlockState(pos);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE_BY_TREES) && s.getFluidState().isEmpty() && !s.isAir()) level.destroyBlock(pos, false);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 200.0D * 200.0D;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
