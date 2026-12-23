package ru.betsy;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Заводная игрушка: брошенная тикает 15 секунд и уводит Бэтси на звук. Потом её можно подобрать. */
public class ToyItem extends Item {
    private static final String WIND = "betsy_wind";
    private static final int WIND_TICKS = 300;

    public ToyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.7F);
        if (!level.isClientSide) {
            ItemStack thrown = stack.copy();
            thrown.setCount(1);
            ItemEntity toy = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3D, player.getZ(), thrown);
            toy.setDeltaMovement(player.getViewVector(1.0F).scale(0.85D).add(0.0D, 0.12D, 0.0D));
            wind(toy);
            level.addFreshEntity(toy);
        }
        player.getCooldowns().addCooldown(this, 30);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void wind(ItemEntity toy) {
        toy.getPersistentData().putInt(WIND, WIND_TICKS);
        toy.setPickUpDelay(WIND_TICKS + 20);
        toy.setUnlimitedLifetime();
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity toy) {
        if (!(toy.level() instanceof ServerLevel level)) return false;
        int wind = toy.getPersistentData().getInt(WIND);
        if (wind <= 0) return false;
        toy.getPersistentData().putInt(WIND, --wind);
        if (wind % 8 == 0) level.playSound(null, toy.getX(), toy.getY(), toy.getZ(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.NEUTRAL, 1.6F, wind % 16 == 0 ? 1.6F : 1.3F);
        if (wind % 20 == 0) level.sendParticles(ParticleTypes.NOTE, toy.getX(), toy.getY() + 0.5D, toy.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        if (wind == 0) {
            // Завод кончился: пружина чуть изношена, игрушку можно забрать
            toy.setNoPickUpDelay();
            ItemStack used = stack.copy();
            used.setDamageValue(used.getDamageValue() + 1);
            if (used.getDamageValue() >= used.getMaxDamage()) toy.discard();
            else toy.setItem(used);
        }
        return false;
    }

    /** Ближайшая тикающая игрушка. */
    public static ItemEntity nearest(ServerLevel level, Entity to, double range) {
        List<ItemEntity> toys = level.getEntitiesOfClass(ItemEntity.class, to.getBoundingBox().inflate(range),
                e -> e.isAlive() && e.getItem().getItem() instanceof ToyItem && e.getPersistentData().getInt(WIND) > 0);
        ItemEntity best = null;
        for (ItemEntity toy : toys) {
            if (best == null || toy.distanceToSqr(to) < best.distanceToSqr(to)) best = toy;
        }
        return best;
    }
}
