package ru.betsy;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Заводыш: сломанная игрушка Бэтси. Замирает, пока на неё смотрят, и бежит, стоит отвернуться. */
public class WinderEntity extends Monster {
    private UUID victim;
    private int life = 20 * 90, bite, grace = 30;
    private boolean asleep;

    public WinderEntity(EntityType<? extends WinderEntity> type, Level level) {
        super(type, level);
        xpReward = 4;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    public void setup(ServerPlayer p, boolean sleeping) {
        victim = p.getUUID();
        asleep = sleeping;
    }

    /** Смотрит ли на неё хоть кто-нибудь. */
    private boolean watched() {
        for (Player p : level().players()) {
            if (p.isSpectator() || distanceToSqr(p) > 48.0D * 48.0D) continue;
            Vec3 to = position().add(0.0D, 0.4D, 0.0D).subtract(p.getEyePosition());
            double dot = p.getViewVector(1.0F).dot(to.normalize());
            if (dot > 0.52D && p.hasLineOfSight(this)) return true;
        }
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player p = victim == null ? level.getNearestPlayer(this, 32.0D) : level.getPlayerByUUID(victim);
        if (--life <= 0 && !watched() || p != null && victim != null && (!p.isAlive() || distanceToSqr(p) > 70.0D * 70.0D)) {
            discard();
            return;
        }
        if (bite > 0) bite--;
        if (p == null || p.isCreative() || p.isSpectator()) {
            freeze();
            return;
        }
        if (asleep) {
            // Лежит у шкатулки, пока не подойдут
            freeze();
            if (distanceToSqr(p) < 36.0D) {
                asleep = false;
                level.playSound(null, blockPosition(), ModSounds.TICKING.get(), getSoundSource(), 0.8F, 1.7F);
            }
            return;
        }
        if (grace > 0) grace--;
        if (grace > 0 || watched()) {
            freeze();
            getLookControl().setLookAt(p, 90.0F, 90.0F);
            return;
        }
        getNavigation().moveTo(p, 1.0D);
        getLookControl().setLookAt(p, 60.0F, 60.0F);
        if (tickCount % 7 == 0) level.playSound(null, blockPosition(), ModSounds.TICKING.get(), getSoundSource(), 0.35F, 1.6F + random.nextFloat() * 0.3F);
        if (bite == 0 && distanceToSqr(p) < 1.9D && hasLineOfSight(p)) {
            bite = 35;
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (doHurtTarget(p)) level.playSound(null, blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, getSoundSource(), 0.8F, 1.7F);
        }
    }

    private void freeze() {
        getNavigation().stop();
        setDeltaMovement(0.0D, Math.min(0.0D, getDeltaMovement().y), 0.0D);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5D, getZ(), 18, 0.2D, 0.2D, 0.2D, 0.4D);
        level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, getSoundSource(), 0.4F, 1.8F);
        spawnAtLocation(Items.IRON_NUGGET, 0);
        if (random.nextInt(8) == 0) spawnAtLocation(BetsyMod.TOY.get(), 0);
        // Бэтси слышит, как ломают её игрушки
        if (source.getEntity() instanceof ServerPlayer p) Director.hurry(p, 12);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean done = super.hurt(source, amount);
        if (done && source.getEntity() instanceof LivingEntity) grace = 0;
        return done;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        super.knockback(strength * 1.6D, x, z); // лёгкая
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COPPER_HIT;
    }

    @Override
    public int getMaxHeadXRot() {
        return Mth.floor(60.0F);
    }
}
