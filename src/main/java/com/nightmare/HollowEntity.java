package com.nightmare;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HollowEntity extends Monster {
	private static final int VISIT_TICKS = 20 * 150;
	private static final EntityDataAccessor<Boolean> SCARING =
			SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.BOOLEAN);

	private int age;
	private int skillTimer = 120;
	private int buildTimer = 40;
	private int scareTimer;
	private int blinkTimer = 60;
	private int shownIn;
	private int waveTimer;
	private Vec3 wave = Vec3.ZERO;
	private Vec3 waveStep = Vec3.ZERO;

	public HollowEntity(EntityType<? extends HollowEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 500.0)
				.add(Attributes.ATTACK_DAMAGE, 7.0)
				.add(Attributes.MOVEMENT_SPEED, 0.31)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.FOLLOW_RANGE, 64.0)
				.add(Attributes.STEP_HEIGHT, 1.5);
	}

	public boolean isScaring() {
		return entityData.get(SCARING);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SCARING, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 64.0F));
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
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			discard();
			return;
		}

		ServerPlayer victim = null;
		double best = Double.MAX_VALUE;
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive()) continue;
			double distance = distanceToSqr(player);
			if (distance < best) {
				best = distance;
				victim = player;
			}
		}
		// Victim died or left: leave without a word.
		if (victim == null) {
			discard();
			return;
		}

		if (age == 0) {
			play(level, victim.position(), Nightmare.APPEAR, 1.0F);
			victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0), this);
		}
		if (++age >= VISIT_TICKS) {
			play(level, victim.position(), Nightmare.VANISH, 1.0F);
			level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.5, getZ(), 150, 0.6, 1.2, 0.6, 0.15);
			Hauntings.farewell(level, victim);
			discard();
			return;
		}

		setTarget(victim.isCreative() ? null : victim);
		if (distanceTo(victim) > 24) appearBehind(level, victim, 10.0);

		// Flickers: gone for a few ticks, then somewhere else close by.
		if (--blinkTimer <= 0) {
			setInvisible(true);
			level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.5, getZ(), 25, 0.3, 0.9, 0.3, 0.05);
			double angle = random.nextDouble() * Math.PI * 2;
			double range = 3.0 + random.nextDouble() * 6.0;
			BlockPos pos = BlockPos.containing(victim.getX() + Math.cos(angle) * range, victim.getY(), victim.getZ() + Math.sin(angle) * range);
			if (level.noCollision(getType().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
				teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				getNavigation().stop();
			}
			blinkTimer = 15 + random.nextInt(35);
			shownIn = 3 + random.nextInt(6);
		}
		if (shownIn > 0 && --shownIn == 0) setInvisible(false);

		if (--buildTimer <= 0) {
			Hauntings.build(level, victim);
			buildTimer = 200;
		}
		if (--skillTimer <= 0) {
			useSkill(level, victim);
			skillTimer = 100 + random.nextInt(80);
		}
		if (scareTimer > 0 && --scareTimer == 0) entityData.set(SCARING, false);
		tickWave(level, victim);

		if (age % 4 == 0) {
			level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.3, getZ(), 3, 0.3, 0.1, 0.3, 0.0);
		}
	}

	private void useSkill(ServerLevel level, ServerPlayer victim) {
		switch (random.nextInt(5)) {
			case 0 -> {
				appearBehind(level, victim, 3.0);
				play(level, position(), Nightmare.WHISPER, 0.8F);
			}
			case 1 -> {
				victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0), this);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
				play(level, victim.position(), Nightmare.WHISPER, 0.5F);
			}
			case 2 -> { // A crack of ash races along the ground.
				wave = position();
				waveStep = victim.position().subtract(position()).normalize().scale(0.7);
				waveTimer = 40;
				play(level, position(), Nightmare.STRIKE, 0.6F);
			}
			case 3 -> {
				Vec3 look = victim.getViewVector(1.0F);
				play(level, victim.position().subtract(look.scale(4.0)), Nightmare.STEPS, 0.9F);
			}
			default -> scare(level);
		}
	}

	private void tickWave(ServerLevel level, ServerPlayer victim) {
		if (waveTimer <= 0) return;
		waveTimer--;
		wave = wave.add(waveStep);
		level.sendParticles(ParticleTypes.SOUL, wave.x, wave.y + 0.2, wave.z, 8, 0.3, 0.1, 0.3, 0.01);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, wave.x, wave.y + 0.2, wave.z, 6, 0.3, 0.4, 0.3, 0.01);
		if (victim.position().distanceToSqr(wave) < 2.0 && !victim.isCreative()) {
			victim.hurtServer(level, damageSources().mobAttack(this), 5.0F);
			waveTimer = 0;
		}
	}

	private void appearBehind(ServerLevel level, ServerPlayer victim, double distance) {
		Vec3 look = victim.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 spot = victim.position().subtract(look.scale(distance));
		level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.5, getZ(), 60, 0.4, 1.0, 0.4, 0.1);
		BlockPos pos = BlockPos.containing(spot);
		for (int up = 0; up < 6; up++) {
			if (level.noCollision(getType().getSpawnAABB(pos.getX() + 0.5, pos.getY() + up, pos.getZ() + 0.5))) {
				teleportTo(pos.getX() + 0.5, pos.getY() + up, pos.getZ() + 0.5);
				getNavigation().stop();
				return;
			}
		}
	}

	private void scare(ServerLevel level) {
		entityData.set(SCARING, true);
		scareTimer = 14;
		play(level, position(), Nightmare.SCARE, 1.0F);
	}

	private void play(ServerLevel level, Vec3 at, SoundEvent event, float pitch) {
		level.playSound(null, at.x, at.y, at.z, event, SoundSource.HOSTILE, 1.5F, pitch);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			play(level, living.position(), Nightmare.STRIKE, 1.0F);
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, living.getX(), living.getY() + 1, living.getZ(), 12, 0.4, 0.5, 0.4, 0.1);
			if (random.nextInt(3) == 0) scare(level);
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return Nightmare.WHISPER;
	}

	@Override
	protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
		return Nightmare.STRIKE;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return Nightmare.VANISH;
	}
}
