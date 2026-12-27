package com.nightmare;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Sits far away in its own filth until someone comes close. */
public class MutantEntity extends Monster {
	public static final int MORPH_TICKS = 40;
	private static final int GIVE_UP_TICKS = 20 * 20;
	private static final EntityDataAccessor<Integer> MORPH =
			SynchedEntityData.defineId(MutantEntity.class, EntityDataSerializers.INT);

	private boolean awake;
	private int chaseTicks;
	private int sitTicks;
	private Object gore;

	public MutantEntity(EntityType<? extends MutantEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 120.0)
				.add(Attributes.ATTACK_DAMAGE, 11.0)
				.add(Attributes.MOVEMENT_SPEED, 0.32)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
				.add(Attributes.FOLLOW_RANGE, 64.0)
				.add(Attributes.STEP_HEIGHT, 1.5);
	}

	public int morph() {
		return entityData.get(MORPH);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(MORPH, 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean onClimbable() {
		return (awake && horizontalCollision) || super.onClimbable();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (!awake && source.getEntity() instanceof ServerPlayer) wake(level);
		return super.hurtServer(level, source, amount);
	}

	private void wake(ServerLevel level) {
		awake = true;
		play(level, Nightmare.CRUNCH, 0.8F);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			leave(level);
			return;
		}
		if (gore == null && onGround()) gore = Hauntings.gore(level, blockPosition());

		ServerPlayer victim = null;
		double best = Double.MAX_VALUE;
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || player.isCreative() || !player.isAlive()) continue;
			double distance = distanceToSqr(player);
			if (distance < best) {
				best = distance;
				victim = player;
			}
		}

		if (!awake) {
			setTarget(null);
			getNavigation().stop();
			if (victim != null && best < 11 * 11) wake(level);
			else if (++sitTicks > 20 * 300) leave(level);
			return;
		}
		if (victim == null) {
			leave(level);
			return;
		}

		int morph = morph();
		if (morph < MORPH_TICKS) {
			// Still growing: hold still and crack.
			setTarget(null);
			getNavigation().stop();
			entityData.set(MORPH, morph + 1);
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 1.5, getZ(), 4, 0.5, 0.8, 0.5, 0.1);
			if (morph == MORPH_TICKS - 5) {
				play(level, Nightmare.SCREECH, 1.0F);
				daze(victim, 140);
			}
			return;
		}

		setTarget(victim);
		if (++chaseTicks >= GIVE_UP_TICKS) {
			leave(level);
			return;
		}
		if (chaseTicks % 70 == 0 && best < 20 * 20) {
			play(level, Nightmare.SCREECH, 0.9F + random.nextFloat() * 0.3F);
			daze(victim, 100);
		}
		if (chaseTicks % 30 == 0) play(level, Nightmare.GURGLE, 1.0F);
		level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.5, getZ(), 12, 2.0, 1.5, 2.0, 0.0);
	}

	private void daze(ServerPlayer player, int ticks) {
		player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ticks, 0), this);
		player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks / 2, 0), this);
	}

	private void leave(ServerLevel level) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 120, 0.6, 1.2, 0.6, 0.05);
		play(level, Nightmare.GURGLE, 0.6F);
		Hauntings.dismiss(gore);
		discard();
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		Hauntings.dismiss(gore);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (morph() < MORPH_TICKS) return false;
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			// A successful hit means it has caught up, so the 20 seconds start again.
			chaseTicks = 0;
			living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
			play(level, Nightmare.CRUNCH, 1.3F);
		}
		return hit;
	}

	private void play(ServerLevel level, SoundEvent event, float pitch) {
		level.playSound(null, getX(), getY(), getZ(), event, SoundSource.HOSTILE, 1.5F, pitch);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return Nightmare.GURGLE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return Nightmare.CRUNCH;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return Nightmare.SCREECH;
	}
}
