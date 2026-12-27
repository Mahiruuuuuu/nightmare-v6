package com.nightmare;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;

/** Decides when the Hollow One comes. */
public class Director {
	private int countdown = 20 * 60;

	private int mutantCountdown = 20 * 70;

	private void tickMutant(MinecraftServer server) {
		if (--mutantCountdown > 0) return;
		mutantCountdown = 100;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (player.isSpectator() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL) continue;
			if (!level.getEntitiesOfClass(MutantEntity.class, player.getBoundingBox().inflate(96)).isEmpty()) continue;

			double angle = level.getRandom().nextDouble() * Math.PI * 2;
			BlockPos pos = player.blockPosition().offset((int) (Math.cos(angle) * 26), 6, (int) (Math.sin(angle) * 26));
			if (!level.hasChunkAt(pos)) continue;
			// Walk down to the ground.
			for (int i = 0; i < 16 && level.getBlockState(pos.below()).isAir(); i++) pos = pos.below();
			if (level.getBlockState(pos.below()).isAir() || !level.getBlockState(pos).isAir()) continue;
			if (Nightmare.MUTANT.spawn(level, pos, EntitySpawnReason.EVENT) != null) {
				mutantCountdown = 20 * (120 + level.getRandom().nextInt(90));
			}
		}
	}

	private int giantCountdown = 20 * 100;

	private void tickGiant(MinecraftServer server) {
		if (--giantCountdown > 0) return;
		giantCountdown = 100;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			// Daylight only, and only where there is open sky.
			if (player.isSpectator() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL) continue;
			if (!level.isBrightOutside() || !level.canSeeSky(player.blockPosition())) continue;
			if (!level.getEntitiesOfClass(GiantEntity.class, player.getBoundingBox().inflate(128)).isEmpty()) continue;

			double angle = level.getRandom().nextDouble() * Math.PI * 2;
			BlockPos pos = player.blockPosition().offset((int) (Math.cos(angle) * 45), 0, (int) (Math.sin(angle) * 45));
			if (!level.hasChunkAt(pos)) continue;
			pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
			if (Nightmare.GIANT.spawn(level, pos, EntitySpawnReason.EVENT) != null) {
				giantCountdown = 20 * (180 + level.getRandom().nextInt(180));
			}
		}
	}

	public void tick(MinecraftServer server) {
		tickGiant(server);
		tickMutant(server);
		if (--countdown > 0) return;
		countdown = 100;

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (player.isSpectator() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL) continue;
			if (!level.getEntitiesOfClass(HollowEntity.class, player.getBoundingBox().inflate(96)).isEmpty()) continue;

			BlockPos pos = player.blockPosition().offset(level.getRandom().nextInt(17) - 8, 0, 12);
			if (Nightmare.HOLLOW.spawn(level, pos, EntitySpawnReason.EVENT) != null) {
				// Next visit in 3 to 6 minutes (the visit itself lasts 2.5).
				countdown = 20 * (180 + level.getRandom().nextInt(180));
			}
		}
	}
}
