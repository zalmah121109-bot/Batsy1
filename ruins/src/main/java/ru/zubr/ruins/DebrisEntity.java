package ru.zubr.ruins;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Падающий обломок. Бьёт тех, на кого упал, и остаётся лежать блоком. */
public class DebrisEntity extends FallingBlockEntity {
    private double top;
    private final Set<Integer> struck = new HashSet<>();

    public DebrisEntity(EntityType<? extends DebrisEntity> type, Level level) {
        super(type, level);
    }

    static void drop(ServerLevel level, BlockPos pos, BlockState state, Vec3 push) {
        drop(level, new Vec3(pos.getX() + 0.5D, pos.getY() + 0.01D, pos.getZ() + 0.5D), state, push);
    }

    static void drop(ServerLevel level, Vec3 at, BlockState state, Vec3 push) {
        DebrisEntity e = new DebrisEntity(ZubrRuins.DEBRIS.get(), level);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockState", NbtUtils.writeBlockState(state));
        tag.putInt("Time", 1);
        tag.putBoolean("DropItem", level.random.nextInt(3) == 0);
        tag.putBoolean("HurtEntities", false); // бьёт сам, см. crush
        e.readAdditionalSaveData(tag);
        e.setPos(at);
        e.xo = e.getX();
        e.yo = e.getY();
        e.zo = e.getZ();
        e.top = e.getY();
        e.setStartPos(BlockPos.containing(at));
        e.setDeltaMovement(push);
        level.addFreshEntity(e);
    }

    @Override
    public void tick() {
        // Скорость до падения: при касании земли игра её обнуляет
        double speed = -getDeltaMovement().y;
        top = Math.max(top, getY());
        super.tick();
        if (level() instanceof ServerLevel level && speed > 0.2D) crush(level, speed);
    }

    /** Придавливает всех, кто под обломком. Чем тяжелее блок и чем дольше он летел, тем больнее. */
    private void crush(ServerLevel level, double speed) {
        BlockState state = getBlockState();
        float weight = Matter.wood(state) ? 0.9F : state.getSoundType() == SoundType.WOOL ? 0.1F : state.getSoundType() == SoundType.METAL || state.getSoundType() == SoundType.NETHERITE_BLOCK ? 1.5F : 1.0F;
        float damage = Math.min(60.0F, (8.0F + (float) Math.max(0.0D, top - getY()) * 5.5F) * weight);
        AABB way = getBoundingBox().inflate(0.05D, 0.0D, 0.05D).expandTowards(0.0D, -Math.min(1.0D, speed), 0.0D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, way, e -> e.isAlive() && !e.isSpectator())) {
            if (!struck.add(e.getId()) || e.invulnerableTime > 15) continue; // каждый обломок бьёт один раз
            e.invulnerableTime = 0; // иначе из сотни обломков засчитался бы один
            e.hurt(damageSources().fallingBlock(this), damage);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean landed = reason == RemovalReason.DISCARDED && !isRemoved() && onGround();
        super.remove(reason);
        if (landed && level() instanceof ServerLevel level) Ruins.landed(level, this, Math.max(0.0D, top - getY()));
    }
}
