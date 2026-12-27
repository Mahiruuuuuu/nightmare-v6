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
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A huge black figure that waves from far away, then comes straight through everything. */
public class GiantEntity extends Monster {
	private static final EntityDataAccessor<Boolean> CHASING =
			SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.BOOLEAN);
	private int idleTicks;
	private int chaseTicks;

	public GiantEntity(EntityType<? extends GiantEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 400.0)
				.add(Attributes.ATTACK_DAMAGE, 10.0)
				.add(Attributes.MOVEMENT_SPEED, 0.33)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.SCALE, 2.1)
				.add(Attributes.FOLLOW_RANGE, 96.0)
				.add(Attributes.STEP_HEIGHT, 2.0);
	}

	public boolean isChasing() {
		return entityData.get(CHASING);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CHASING, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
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
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive()) continue;
			if (victim == null || distanceToSqr(player) < distanceToSqr(victim)) victim = player;
		}
		if (victim == null || distanceTo(victim) > 100) {
			vanish(level);
			return;
		}

		// Always face the player.
		float yaw = (float) (Mth.atan2(victim.getZ() - getZ(), victim.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);

		if (!isChasing()) {
			if (tickCount % 50 == 0) play(level, Nightmare.GIANT_CALL, 0.8F, 4.0F);
			Vec3 toMe = getEyePosition().subtract(victim.getEyePosition()).normalize();
			boolean seen = victim.getViewVector(1.0F).dot(toMe) > 0.9 && victim.hasLineOfSight(this);
			if (!victim.isCreative() && (distanceTo(victim) < 16 || (seen && distanceTo(victim) < 32))) {
				entityData.set(CHASING, true);
				play(level, Nightmare.GIANT_ROAR, 1.0F, 5.0F);
			} else if (++idleTicks > 20 * 120) {
				vanish(level);
			}
			return;
		}

		if (victim.isCreative() || ++chaseTicks > 20 * 45) {
			vanish(level);
			return;
		}
		smash(level, victim);
		// Head straight for the player: walls are no reason to walk around.
		getMoveControl().setWantedPosition(victim.getX(), victim.getY(), victim.getZ(), 1.0);
		if (horizontalCollision && onGround()) getJumpControl().jump();

		if (distanceTo(victim) < 4.0F && chaseTicks % 20 == 0) doHurtTarget(level, victim);
		if (chaseTicks % 80 == 1) {
			victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0), this);
			victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), this);
			play(level, Nightmare.GIANT_ROAR, 0.7F + random.nextFloat() * 0.5F, 4.0F);
		}
		level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.5, getZ(), 6, 0.8, 0.3, 0.8, 0.02);
	}

	/** Breaks what is in the way. Bedrock and containers such as chests are left alone. */
	private void smash(ServerLevel level, ServerPlayer victim) {
		AABB body = getBoundingBox().inflate(0.7, 0.0, 0.7);
		boolean digDown = victim.getY() < getY() - 2 && Math.abs(victim.getX() - getX()) < 4 && Math.abs(victim.getZ() - getZ()) < 4;
		BlockPos from = BlockPos.containing(body.minX, body.minY + (digDown ? -1 : 0.2), body.minZ);
		BlockPos to = BlockPos.containing(body.maxX, body.maxY, body.maxZ);
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity()) continue;
			if (state.getDestroySpeed(level, pos) < 0) continue;
			level.destroyBlock(pos, false);
		}
	}

	private void vanish(ServerLevel level) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 3, getZ(), 200, 1.0, 2.5, 1.0, 0.05);
		play(level, Nightmare.GIANT_CALL, 0.4F, 4.0F);
		discard();
	}

	private void play(ServerLevel level, SoundEvent event, float pitch, float volume) {
		level.playSound(null, getX(), getY(), getZ(), event, SoundSource.HOSTILE, volume, pitch);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return Nightmare.GIANT_CALL;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return Nightmare.GIANT_ROAR;
	}
}
