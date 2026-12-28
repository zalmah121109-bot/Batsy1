package ru.zubr.ruins;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Падающий обломок. Бьёт тех, на кого упал, и остаётся лежать блоком. */
public class DebrisEntity extends FallingBlockEntity {
    private double top;

    public DebrisEntity(EntityType<? extends DebrisEntity> type, Level level) {
        super(type, level);
    }

    static void drop(ServerLevel level, BlockPos pos, BlockState state, Vec3 push) {
        DebrisEntity e = new DebrisEntity(ZubrRuins.DEBRIS.get(), level);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockState", NbtUtils.writeBlockState(state));
        tag.putInt("Time", 1);
        tag.putBoolean("DropItem", level.random.nextInt(3) == 0);
        tag.putBoolean("HurtEntities", true);
        tag.putFloat("FallHurtAmount", Matter.wood(state) ? 0.8F : 1.4F);
        tag.putInt("FallHurtMax", 16);
        e.readAdditionalSaveData(tag);
        e.setPos(pos.getX() + 0.5D, pos.getY() + 0.01D, pos.getZ() + 0.5D);
        e.xo = e.getX();
        e.yo = e.getY();
        e.zo = e.getZ();
        e.top = e.getY();
        e.setStartPos(pos);
        e.setDeltaMovement(push);
        level.addFreshEntity(e);
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean landed = reason == RemovalReason.DISCARDED && !isRemoved() && onGround();
        super.remove(reason);
        if (landed && level() instanceof ServerLevel level) Ruins.landed(level, this, Math.max(0.0D, top - getY()));
    }
}
