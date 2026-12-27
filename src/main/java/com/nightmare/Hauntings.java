package com.nightmare;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Temporary structures and floating messages. Everything here removes itself. */
public final class Hauntings {
	private record Placed(BlockPos pos, BlockState state) { }

	private static final class Temp {
		final ServerLevel level;
		final List<Placed> blocks = new ArrayList<>();
		ArmorStand text;
		int life;

		Temp(ServerLevel level, int life) {
			this.level = level;
			this.life = life;
		}

		void place(BlockPos pos, Block block) {
			// Only fill air, so the player's own builds are never replaced.
			if (!level.hasChunkAt(pos) || !level.getBlockState(pos).isAir()) return;
			BlockState state = block.defaultBlockState();
			level.setBlockAndUpdate(pos, state);
			blocks.add(new Placed(pos, state));
		}

		void remove() {
			for (int i = blocks.size() - 1; i >= 0; i--) {
				Placed placed = blocks.get(i);
				if (level.getBlockState(placed.pos()).is(placed.state().getBlock())) {
					level.setBlockAndUpdate(placed.pos(), Blocks.AIR.defaultBlockState());
				}
			}
			if (text != null) text.discard();
		}
	}

	private static final List<Temp> ACTIVE = new ArrayList<>();

	private Hauntings() { }

	public static void tick(MinecraftServer server) {
		Iterator<Temp> it = ACTIVE.iterator();
		while (it.hasNext()) {
			Temp temp = it.next();
			if (--temp.life <= 0) {
				temp.remove();
				it.remove();
			}
		}
	}

	public static void clearAll() {
		ACTIVE.forEach(Temp::remove);
		ACTIVE.clear();
	}

	public static void build(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		double angle = random.nextDouble() * Math.PI * 2;
		int range = 7 + random.nextInt(8);
		BlockPos base = player.blockPosition().offset((int) (Math.cos(angle) * range), 0, (int) (Math.sin(angle) * range));
		for (int i = 0; i < 6 && level.getBlockState(base.below()).isAir(); i++) base = base.below();

		Temp temp = new Temp(level, 20 * 30);
		switch (random.nextInt(5)) {
			case 0 -> { // Black gate
				for (int y = 0; y < 5; y++) {
					temp.place(base.offset(-2, y, 0), Blocks.BLACKSTONE);
					temp.place(base.offset(2, y, 0), Blocks.BLACKSTONE);
				}
				for (int x = -3; x <= 3; x++) temp.place(base.offset(x, 5, 0), Blocks.BLACKSTONE);
				temp.place(base.offset(0, 4, 0), Blocks.SOUL_LANTERN);
			}
			case 1 -> { // Giant fingers reaching out of the ground
				for (int i = 0; i < 5; i++) {
					int height = 2 + random.nextInt(4);
					for (int y = 0; y < height; y++) temp.place(base.offset(i * 2 - 4, y, i % 2), Blocks.BONE_BLOCK);
					temp.place(base.offset(i * 2 - 4, height, i % 2 + 1), Blocks.BONE_BLOCK);
				}
			}
			case 2 -> { // Circle of lights
				for (int i = 0; i < 8; i++) {
					BlockPos post = base.offset((int) Math.round(Math.cos(i * Math.PI / 4) * 4), 0,
							(int) Math.round(Math.sin(i * Math.PI / 4) * 4));
					temp.place(post, Blocks.OAK_FENCE);
					temp.place(post.above(), Blocks.OAK_FENCE);
					temp.place(post.above(2), Blocks.SOUL_LANTERN);
				}
			}
			case 3 -> { // Ribcage
				for (int z = 0; z < 8; z += 2) {
					for (int y = 0; y < 4; y++) {
						temp.place(base.offset(-3, y, z), Blocks.BONE_BLOCK);
						temp.place(base.offset(3, y, z), Blocks.BONE_BLOCK);
					}
					for (int x = -2; x <= 2; x++) temp.place(base.offset(x, 4, z), Blocks.BONE_BLOCK);
				}
			}
			default -> { // Web nest
				for (int i = 0; i < 45; i++) {
					temp.place(base.offset(random.nextInt(7) - 3, random.nextInt(4), random.nextInt(7) - 3), Blocks.COBWEB);
				}
			}
		}
		ACTIVE.add(temp);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, base.getX(), base.getY() + 2, base.getZ(), 80, 2, 2, 2, 0.02);
	}

	/** The filth around a sitting Mangled. Returns a handle for dismiss(). */
	public static Object gore(ServerLevel level, BlockPos center) {
		RandomSource random = level.getRandom();
		Temp temp = new Temp(level, 20 * 330);
		for (int i = 0; i < 45; i++) {
			BlockPos pos = center.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
			if (pos.closerThan(center, 1.5) || level.getBlockState(pos.below()).isAir()) continue;
			int roll = random.nextInt(10);
			if (roll < 4) temp.place(pos, Blocks.NETHER_WART_BLOCK);
			else if (roll < 6) temp.place(pos, Blocks.BONE_BLOCK);
			else if (roll < 9) temp.place(pos, Blocks.COBWEB);
			else {
				temp.place(pos, Blocks.OAK_FENCE);
				temp.place(pos.above(), Blocks.BONE_BLOCK);
			}
		}
		ACTIVE.add(temp);
		return temp;
	}

	public static void dismiss(Object handle) {
		if (handle instanceof Temp temp && ACTIVE.remove(temp)) temp.remove();
	}

	public static void farewell(ServerLevel level, ServerPlayer player) {
		for (int i = 0; i < 8; i++) {
			double angle = i * Math.PI / 4;
			ArmorStand stand = new ArmorStand(level, player.getX() + Math.cos(angle) * 4, player.getY(),
					player.getZ() + Math.sin(angle) * 4);
			stand.setInvisible(true);
			stand.setNoGravity(true);
			stand.setInvulnerable(true);
			stand.setCustomName(Component.literal("§4§lI will comeback soon"));
			stand.setCustomNameVisible(true);
			level.addFreshEntity(stand);
			Temp temp = new Temp(level, 20 * 20);
			temp.text = stand;
			ACTIVE.add(temp);
		}
		player.sendSystemMessage(Component.literal("§4§lI will comeback soon"));
	}
}
