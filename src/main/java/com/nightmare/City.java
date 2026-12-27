package com.nightmare;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Builds an abandoned city over many ticks. It replaces whatever terrain is in the way. */
public final class City {
	private static final int LOTS = 5;
	private static final int CELL = 36;
	private static final int ROAD = 8;
	private static final int SIZE = LOTS * CELL + ROAD;
	private static final int HEIGHT = 50;

	private record Area(ServerLevel level, BlockPos origin) { }

	private static final Deque<Runnable> TASKS = new ArrayDeque<>();
	private static final List<Area> CITIES = new ArrayList<>();
	private static final Random RANDOM = new Random();
	private static ServerLevel world;
	private static BlockPos origin;
	private static int budget;
	private static int ticks;

	private City() { }

	public static void reset() {
		TASKS.clear();
		CITIES.clear();
	}

	public static void start(ServerPlayer player) {
		if (!TASKS.isEmpty()) {
			player.sendSystemMessage(Component.literal("Thành phố đang được xây, hãy đợi."));
			return;
		}
		world = player.level();
		origin = player.blockPosition().offset(12, -1, -SIZE / 2);

		// 1. Clear the space and lay the ground.
		for (int x = 0; x < SIZE; x += 8) {
			for (int z = 0; z < SIZE; z += 8) {
				int cx = x;
				int cz = z;
				TASKS.add(() -> ground(cx, cz));
			}
		}
		// 2. Streets.
		for (int i = 0; i <= LOTS; i++) {
			int line = i * CELL;
			for (int from = 0; from < SIZE; from += 24) {
				int start = from;
				TASKS.add(() -> street(line, start, true));
				TASKS.add(() -> street(line, start, false));
			}
		}
		// 3. Twenty five lots of buildings.
		String[] plan = {
				"flats", "office", "market", "flats", "gas",
				"school", "tower", "park", "hospital", "flats",
				"office", "police", "tower", "library", "office",
				"flats", "hospital", "park", "tower", "school",
				"warehouse", "office", "market", "flats", "office"};
		for (int i = 0; i < plan.length; i++) {
			int x = (i % LOTS) * CELL + ROAD + 3;
			int z = (i / LOTS) * CELL + ROAD + 3;
			lot(plan[i], x, z);
		}
		TASKS.add(() -> {
			CITIES.add(new Area(world, origin));
			populate();
			player.sendSystemMessage(Component.literal("§4§lThành phố chết đã hiện ra... và nó không trống."));
		});
		player.sendSystemMessage(Component.literal("§7Đang xây thành phố ở phía Đông của bạn, mất vài phút..."));
	}

	public static void tick(MinecraftServer server) {
		budget = 5000;
		int reads = 0;
		while (!TASKS.isEmpty() && budget > 0 && reads++ < 12) TASKS.poll().run();

	}

	private static void populate() {
		for (int i = 0; i < 20; i++) {
			// Spawn on the sidewalks.
			BlockPos pos = origin.offset(RANDOM.nextInt(LOTS) * CELL + ROAD + 1, 1, RANDOM.nextInt(SIZE - 4) + 2);
			EntityType<?> host = switch (i % 4) {
				case 0 -> EntityType.VILLAGER;
				case 1 -> EntityType.COW;
				case 2 -> EntityType.PIG;
				default -> EntityType.SHEEP;
			};
			host.spawn(world, pos, EntitySpawnReason.EVENT);
		}
	}

	// ---- block helpers (coordinates are relative to the city corner; y=0 is the ground) ----

	private static void set(int x, int y, int z, Block block) {
		BlockPos pos = origin.offset(x, y, z);
		if (world.getBlockState(pos).is(block)) return;
		// 18 = tell clients, and skip shape updates.
		world.setBlock(pos, block.defaultBlockState(), 18);
		budget--;
	}

	private static void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		for (int x = x1; x <= x2; x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = z1; z <= z2; z++) set(x, y, z, block);
			}
		}
	}

	private static boolean chance(int percent) {
		return RANDOM.nextInt(100) < percent;
	}

	private static Block weathered() {
		int roll = RANDOM.nextInt(10);
		if (roll == 0) return Blocks.MOSSY_STONE_BRICKS;
		if (roll < 3) return Blocks.CRACKED_STONE_BRICKS;
		return Blocks.STONE_BRICKS;
	}

	private static void ground(int cx, int cz) {
		for (int x = cx; x < Math.min(cx + 8, SIZE); x++) {
			for (int z = cz; z < Math.min(cz + 8, SIZE); z++) {
				set(x, -1, z, Blocks.STONE);
				boolean road = x % CELL < ROAD || z % CELL < ROAD;
				set(x, 0, z, road ? (chance(8) ? Blocks.BLACKSTONE : Blocks.DEEPSLATE_TILES)
						: (chance(10) ? Blocks.MOSS_BLOCK : Blocks.SMOOTH_STONE));
				for (int y = 1; y <= HEIGHT; y++) set(x, y, z, Blocks.AIR);
			}
		}
	}

	/** Lane markings, street lamps, wrecked cars, rubble and dead trees. */
	private static void street(int line, int from, boolean alongZ) {
		for (int i = from; i < Math.min(from + 24, SIZE); i++) {
			if (i % CELL < ROAD) continue;
			if (i % 4 < 2) put(line + 3, 0, i, Blocks.SMOOTH_SANDSTONE, alongZ);
			if (i % 12 == 10) {
				for (int y = 1; y <= 5; y++) put(line, y, i, Blocks.IRON_BARS, alongZ);
				put(line, 6, i, Blocks.SMOOTH_STONE, alongZ);
				put(line + 1, 6, i, Blocks.SMOOTH_STONE, alongZ);
				if (chance(55)) put(line + 1, 7, i, Blocks.SOUL_LANTERN, alongZ);
			}
			if (chance(3)) put(line + 1 + RANDOM.nextInt(6), 1, i, Blocks.COBBLESTONE_SLAB, alongZ);
			if (chance(2)) put(line + 7, 1, i, Blocks.CAULDRON, alongZ);
		}
		if (chance(60)) car(line + 1 + RANDOM.nextInt(3), from + 12, alongZ);
		if (chance(30)) {
			int z = from + 4;
			for (int y = 1; y <= 4; y++) put(line + 7, y, z, Blocks.OAK_FENCE, alongZ);
			put(line + 6, 4, z, Blocks.OAK_FENCE, alongZ);
			put(line + 7, 5, z, Blocks.COBWEB, alongZ);
		}
	}

	private static void put(int across, int y, int along, Block block, boolean alongZ) {
		if (across >= SIZE || along >= SIZE) return;
		if (alongZ) set(across, y, along, block);
		else set(along, y, across, block);
	}

	private static void car(int across, int along, boolean alongZ) {
		if (along + 5 >= SIZE || along % CELL < ROAD) return;
		Block paint = chance(50) ? Blocks.BRICKS : Blocks.TUFF_BRICKS;
		for (int i = 0; i < 5; i++) {
			for (int w = 0; w < 3; w++) {
				boolean wheel = w != 1 && (i == 0 || i == 4);
				put(across + w, 1, along + i, wheel ? Blocks.BLACKSTONE : paint, alongZ);
				if (i > 0 && i < 4) put(across + w, 2, along + i, chance(70) ? Blocks.GLASS : Blocks.COBWEB, alongZ);
			}
		}
		for (int w = 0; w < 3; w++) put(across + w, 3, along + 2, paint, alongZ);
	}

	// ---- lots ----

	private static void lot(String type, int x, int z) {
		if (type.equals("park")) {
			TASKS.add(() -> park(x, z));
			return;
		}
		if (type.equals("gas")) {
			TASKS.add(() -> gasStation(x, z));
			return;
		}
		int floors = switch (type) {
			case "tower" -> 9;
			case "office", "flats" -> 5 + RANDOM.nextInt(2);
			case "hospital" -> 4;
			case "school", "library" -> 3;
			default -> 2;
		};
		Block wall = switch (type) {
			case "flats" -> Blocks.BRICKS;
			case "hospital" -> Blocks.SMOOTH_QUARTZ;
			case "tower" -> Blocks.DEEPSLATE_BRICKS;
			case "office" -> Blocks.POLISHED_ANDESITE;
			case "warehouse" -> Blocks.TUFF_BRICKS;
			default -> null;
		};
		for (int f = 0; f < floors; f++) {
			int level = f;
			TASKS.add(() -> shell(x, z, level * 5, wall, type.equals("tower") || type.equals("office")));
			TASKS.add(() -> interior(type, x, z, level * 5));
		}
		TASKS.add(() -> roof(x, z, floors * 5));
	}

	private static void shell(int x, int z, int base, Block wall, boolean glassy) {
		for (int i = 0; i <= 21; i++) {
			for (int y = 1; y <= 4; y++) {
				boolean window = i % (glassy ? 6 : 4) != 0 && i % 21 != 0 && (glassy ? y < 4 : y == 2 || y == 3);
				for (int[] side : new int[][] {{i, 0}, {i, 21}, {0, i}, {21, i}}) {
					Block block = window ? (chance(25) ? Blocks.AIR : Blocks.GLASS) : (wall != null ? wall : weathered());
					if (!window && chance(3)) block = Blocks.CRACKED_STONE_BRICKS;
					set(x + side[0], base + y, z + side[1], block);
				}
			}
		}
		fill(x, base + 5, z, x + 21, base + 5, z + 21, Blocks.SMOOTH_STONE);
		if (base == 0) fill(x + 9, 1, z, x + 12, 3, z, Blocks.AIR);
		// Ladder shaft from floor to floor.
		fill(x + 2, base + 1, z + 20, x + 2, base + 5, z + 20, Blocks.STONE_BRICKS);
		fill(x + 2, base + 1, z + 19, x + 2, base + 5, z + 19, Blocks.LADDER);
	}

	private static void interior(String type, int x, int z, int base) {
		int y = base + 1;
		// Corridor walls with doorways split each floor into rooms.
		if (!type.equals("warehouse") && !type.equals("market")) {
			for (int i = 1; i <= 20; i++) {
				boolean door = i == 5 || i == 6 || i == 15 || i == 16;
				for (int h = 0; h < 4; h++) {
					if (door && h < 3) continue;
					set(x + i, y + h, z + 9, Blocks.OAK_PLANKS);
					set(x + i, y + h, z + 13, Blocks.OAK_PLANKS);
				}
			}
		}
		switch (type) {
			case "flats" -> {
				for (int rx : new int[] {2, 12}) {
					// Bedroom: bed, wardrobe, desk.
					fill(x + rx, y, z + 2, x + rx + 1, y, z + 3, Blocks.NETHER_WART_BLOCK);
					fill(x + rx, y, z + 1, x + rx + 1, y, z + 1, Blocks.QUARTZ_SLAB);
					fill(x + rx + 6, y, z + 1, x + rx + 7, y + 2, z + 1, Blocks.BARREL);
					table(x + rx + 4, y, z + 6);
					// Kitchen and living room.
					set(x + rx + 2, y, z + 20, Blocks.FURNACE);
					set(x + rx + 3, y, z + 20, Blocks.CAULDRON);
					set(x + rx + 4, y, z + 20, Blocks.CRAFTING_TABLE);
					set(x + rx + 5, y, z + 20, Blocks.BARREL);
					fill(x + rx + 7, y, z + 15, x + rx + 7, y, z + 18, Blocks.OAK_STAIRS);
					table(x + rx + 4, y, z + 16);
					fill(x + rx + 8, y, z + 14, x + rx + 8, y + 1, z + 14, Blocks.BOOKSHELF);
				}
			}
			case "office", "tower" -> {
				for (int dx = 3; dx <= 18; dx += 4) {
					for (int dz : new int[] {3, 6, 16}) {
						set(x + dx, y, z + dz, Blocks.SMOOTH_STONE_SLAB);
						set(x + dx + 1, y, z + dz, Blocks.BARREL);
						if (chance(70)) set(x + dx + 1, y + 1, z + dz, Blocks.BLACKSTONE);
						set(x + dx, y, z + dz + 1, Blocks.OAK_STAIRS);
					}
				}
				for (int dx = 7; dx <= 14; dx++) table(x + dx, y, z + 19);
			}
			case "hospital" -> {
				for (int dx = 3; dx <= 18; dx += 3) {
					for (int dz : new int[] {2, 18}) {
						fill(x + dx, y, z + dz, x + dx, y, z + dz + 1, Blocks.QUARTZ_SLAB);
						fill(x + dx + 1, y, z + dz, x + dx + 1, y + 1, z + dz, Blocks.IRON_BARS);
						if (chance(30)) set(x + dx, y + 1, z + dz, Blocks.COBWEB);
					}
				}
				fill(x + 9, y, z + 5, x + 11, y, z + 5, Blocks.SMOOTH_STONE);
				set(x + 12, y, z + 5, Blocks.BREWING_STAND);
				set(x + 8, y, z + 5, Blocks.CAULDRON);
				set(x + 10, y + 1, z + 5, Blocks.SOUL_LANTERN);
			}
			case "school" -> {
				for (int dx = 3; dx <= 18; dx += 3) {
					for (int dz = 3; dz <= 7; dz += 2) {
						table(x + dx, y, z + dz);
						set(x + dx + 1, y, z + dz, Blocks.OAK_STAIRS);
					}
				}
				fill(x + 4, y + 1, z + 20, x + 16, y + 2, z + 20, Blocks.DEEPSLATE_TILES);
				set(x + 10, y, z + 18, Blocks.LECTERN);
				fill(x + 17, y, z + 15, x + 19, y + 2, z + 15, Blocks.BOOKSHELF);
			}
			case "library" -> {
				for (int dz : new int[] {2, 5, 16, 19}) fill(x + 4, y, z + dz, x + 17, y + 2, z + dz, Blocks.BOOKSHELF);
				for (int dx = 5; dx <= 16; dx += 3) table(x + dx, y, z + 11);
			}
			case "market" -> {
				for (int dx = 4; dx <= 17; dx += 4) {
					for (int dz = 6; dz <= 17; dz++) {
						set(x + dx, y, z + dz, chance(50) ? Blocks.BARREL : Blocks.COMPOSTER);
						set(x + dx, y + 1, z + dz, chance(20) ? Blocks.HAY_BLOCK : Blocks.OAK_FENCE);
						set(x + dx, y + 2, z + dz, Blocks.OAK_SLAB);
					}
				}
				for (int dx = 3; dx <= 15; dx += 6) fill(x + dx, y, z + 3, x + dx + 2, y, z + 3, Blocks.SMOOTH_STONE_SLAB);
			}
			case "police" -> {
				for (int dx = 1; dx <= 20; dx++) fill(x + dx, y, z + 16, x + dx, y + 2, z + 16, Blocks.IRON_BARS);
				for (int dx = 5; dx <= 17; dx += 4) {
					fill(x + dx, y, z + 17, x + dx, y + 2, z + 20, Blocks.IRON_BARS);
					set(x + dx - 2, y, z + 20, Blocks.SMOOTH_STONE_SLAB);
					set(x + dx - 2, y, z + 16, Blocks.AIR);
				}
				for (int dx = 4; dx <= 16; dx += 4) table(x + dx, y, z + 4);
				fill(x + 18, y, z + 2, x + 20, y + 1, z + 2, Blocks.CHEST);
				set(x + 2, y, z + 2, Blocks.ANVIL);
			}
			default -> {
				for (int i = 0; i < 45; i++) {
					int cx = x + 4 + RANDOM.nextInt(15);
					int cz = z + 3 + RANDOM.nextInt(15);
					fill(cx, y, cz, cx + 1, y + RANDOM.nextInt(3), cz, chance(60) ? Blocks.BARREL : Blocks.HAY_BLOCK);
				}
			}
		}
		// Debris, lamps and parasite nests.
		for (int i = 0; i < 6; i++) set(x + 2 + RANDOM.nextInt(18), y + 3, z + 2 + RANDOM.nextInt(18), Blocks.COBWEB);
		if (chance(50)) set(x + 3 + RANDOM.nextInt(15), y, z + 11, Blocks.SOUL_LANTERN);
		if (chance(30)) {
			int nx = x + 4 + RANDOM.nextInt(12);
			int nz = z + 2 + RANDOM.nextInt(4);
			for (int i = 0; i < 30; i++) {
				int px = nx + RANDOM.nextInt(5);
				int pz = nz + RANDOM.nextInt(4);
				set(px, base, pz, chance(50) ? Blocks.SCULK : Blocks.NETHER_WART_BLOCK);
				if (chance(35)) set(px, y + RANDOM.nextInt(4), pz, Blocks.COBWEB);
				if (chance(8)) set(px, y, pz, Blocks.BONE_BLOCK);
			}
		}
	}

	private static void table(int x, int y, int z) {
		set(x, y, z, Blocks.OAK_FENCE);
		set(x, y + 1, z, Blocks.OAK_PRESSURE_PLATE);
	}

	private static void roof(int x, int z, int base) {
		int y = base + 1;
		for (int i = 0; i <= 21; i++) {
			for (int[] side : new int[][] {{i, 0}, {i, 21}, {0, i}, {21, i}}) {
				if (chance(80)) set(x + side[0], y, z + side[1], Blocks.STONE_BRICK_SLAB);
			}
		}
		// Water tank, vents and an antenna.
		fill(x + 14, y, z + 4, x + 18, y + 2, z + 8, Blocks.TUFF_BRICKS);
		fill(x + 4, y, z + 4, x + 6, y, z + 5, Blocks.IRON_BARS);
		for (int h = 0; h < 6; h++) set(x + 8, y + h, z + 14, Blocks.IRON_BARS);
		// Collapsed holes.
		for (int i = 0; i < 4; i++) {
			int hx = x + 2 + RANDOM.nextInt(14);
			int hz = z + 2 + RANDOM.nextInt(14);
			fill(hx, base, hz, hx + 2, base, hz + 2, Blocks.AIR);
		}
	}

	private static void park(int x, int z) {
		fill(x, 0, z, x + 21, 0, z + 21, Blocks.MOSS_BLOCK);
		fill(x + 10, 0, z, x + 11, 0, z + 21, Blocks.DEEPSLATE_TILES);
		fill(x, 0, z + 10, x + 21, 0, z + 11, Blocks.DEEPSLATE_TILES);
		fill(x + 8, 1, z + 8, x + 13, 1, z + 13, Blocks.STONE_BRICK_SLAB);
		fill(x + 10, 1, z + 10, x + 11, 4, z + 11, Blocks.MOSSY_STONE_BRICKS);
		set(x + 10, 5, z + 10, Blocks.SOUL_LANTERN);
		for (int[] tree : new int[][] {{3, 3}, {17, 3}, {3, 17}, {17, 17}}) {
			fill(x + tree[0], 1, z + tree[1], x + tree[0], 6, z + tree[1], Blocks.OAK_LOG);
			fill(x + tree[0] - 2, 5, z + tree[1], x + tree[0] + 2, 5, z + tree[1], Blocks.OAK_FENCE);
			fill(x + tree[0], 7, z + tree[1] - 1, x + tree[0], 7, z + tree[1] + 1, Blocks.COBWEB);
		}
		for (int i = 4; i <= 16; i += 4) {
			set(x + 8, 1, z + i / 4, Blocks.OAK_STAIRS);
			set(x + i, 1, z + 12, Blocks.OAK_STAIRS);
		}
	}

	private static void gasStation(int x, int z) {
		for (int[] post : new int[][] {{2, 2}, {19, 2}, {2, 10}, {19, 10}}) {
			fill(x + post[0], 1, z + post[1], x + post[0], 5, z + post[1], Blocks.POLISHED_ANDESITE);
		}
		fill(x + 1, 6, z + 1, x + 20, 6, z + 11, Blocks.SMOOTH_STONE);
		for (int dx = 6; dx <= 15; dx += 4) {
			fill(x + dx, 1, z + 5, x + dx, 2, z + 5, Blocks.BRICKS);
			set(x + dx, 3, z + 5, Blocks.BLACKSTONE);
			set(x + dx + 1, 1, z + 5, Blocks.IRON_BARS);
		}
		shell(x, z, 0, Blocks.POLISHED_ANDESITE, true);
		// The shop takes the back half: clear the front of the shell for the forecourt.
		fill(x, 1, z, x + 21, 5, z, Blocks.AIR);
		fill(x, 1, z + 1, x, 4, z + 11, Blocks.AIR);
		fill(x + 21, 1, z + 1, x + 21, 4, z + 11, Blocks.AIR);
		fill(x + 1, 1, z + 13, x + 20, 3, z + 13, Blocks.GLASS);
		fill(x + 9, 1, z + 13, x + 12, 3, z + 13, Blocks.AIR);
		for (int dx = 4; dx <= 16; dx += 4) fill(x + dx, 1, z + 16, x + dx, 2, z + 18, Blocks.BARREL);
	}
}
