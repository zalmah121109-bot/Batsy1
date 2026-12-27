package ru.betsy;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Смотритель: хозяин маски. Стоит вдалеке с фонарём и смотрит. Прогоняет Бэтси звоном,
 * но у того, кто носит его маску, забирает её. Бить его бесполезно.
 */
public class KeeperEntity extends Monster {
    private UUID victim;
    private int seen, life = 20 * 75;
    private boolean angry;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerGoals() {}

    public void setup(ServerPlayer p) {
        victim = p.getUUID();
        lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player p = victim == null ? level.getNearestPlayer(this, 48.0D) : level.getPlayerByUUID(victim);
        if (p == null || !p.isAlive() || --life <= 0) {
            leave(level);
            return;
        }
        getLookControl().setLookAt(p, 30.0F, 30.0F);
        if (tickCount == 20) level.playSound(null, blockPosition(), ModSounds.BELL.get(), getSoundSource(), 2.2F, 0.7F);

        // Бэтси его боится
        for (BetsyEntity b : level.getEntitiesOfClass(BetsyEntity.class, getBoundingBox().inflate(40.0D))) {
            if (tickCount == 40) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, b.getX(), b.getY() + 1.4D, b.getZ(), 30, 0.4D, 0.9D, 0.4D, 0.02D);
                level.playSound(null, b.blockPosition(), ModSounds.VANISH.get(), getSoundSource(), 1.4F, 0.9F);
                b.discard();
            }
        }
        double d = distanceTo(p);
        if (MaskItem.isWorn(p) && !p.isCreative() && tickCount > 60) angry = true;
        if (angry) {
            // Идёт к вору не спеша. Можно снять маску, тогда он успокоится
            if (!MaskItem.isWorn(p)) {
                angry = false;
                getNavigation().stop();
                return;
            }
            getNavigation().moveTo(p, 1.0D);
            if (tickCount % 30 == 0) level.playSound(null, blockPosition(), ModSounds.STEP.get(), getSoundSource(), 1.0F, 0.6F);
            if (d < 2.2D) takeMask(level, p);
            return;
        }
        Vec3 to = getEyePosition().subtract(p.getEyePosition()).normalize();
        if (p.getViewVector(1.0F).dot(to) > 0.9D && p.hasLineOfSight(this)) seen++;
        // Подойти к нему нельзя, а долго разглядывать не даст
        if (d < 7.0D || seen > 160) {
            if (d < 7.0D && random.nextInt(3) == 0) gift(level);
            leave(level);
        }
    }

    private void takeMask(ServerLevel level, Player p) {
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        level.playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, getSoundSource(), 1.2F, 0.6F);
        leave(level);
    }

    /** На месте, где он стоял, иногда остаётся заводная игрушка. */
    private void gift(ServerLevel level) {
        level.addFreshEntity(new ItemEntity(level, getX(), getY() + 0.3D, getZ(), new ItemStack(BetsyMod.TOY.get())));
    }

    private void leave(ServerLevel level) {
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.2D, getZ(), 45, 0.3D, 0.9D, 0.3D, 0.01D);
        level.playSound(null, blockPosition(), ModSounds.VANISH.get(), getSoundSource(), 0.9F, 0.7F);
        discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player && level() instanceof ServerLevel level) leave(level);
        return false;
    }
}
