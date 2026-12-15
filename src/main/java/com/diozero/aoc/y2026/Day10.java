package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.IntStream;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.Grid2D;
import com.diozero.aoc.util.Move;

public class Day10 extends Day {
	private static final char CRYSTAL = '#';
	private static final char ROBOT = '@';
	private static final char SHELTER = 'S';

	public static void main(String[] args) {
		new Day10().run();
	}

	@Override
	public String name() {
		return "Icy Expanse";
	}

	@Override
	public String part1(final Path input) throws IOException {
		// Product of per-region minimum instruction counts (independent robots)
		return Long.toString(
				parseRegions(input).stream().mapToLong(Day10::minIndependentCost).reduce(1L, (a, b) -> a * b));
	}

	@Override
	public String part2(final Path input) throws IOException {
		// Product of per-region minimum broadcast instruction counts
		return Long
				.toString(parseRegions(input).stream().mapToLong(Day10::minBroadcastCost).reduce(1L, (a, b) -> a * b));
	}

	/** Splits the file on blank lines and returns one {@link Grid2D} per region. */
	private static List<Grid2D<Character>> parseRegions(Path input) throws IOException {
		List<String> allLines = Files.readAllLines(input);
		return groupByBlankLines(allLines).stream().filter(lines -> !lines.isEmpty()).map(Day10::toGrid).toList();
	}

	/** Groups lines into sub-lists, splitting on blank (or whitespace-only) lines. */
	private static List<List<String>> groupByBlankLines(List<String> lines) {
		final List<List<String>> groups = new ArrayList<>();
		List<String> current = new ArrayList<>();
		for (String line : lines) {
			if (line.isBlank()) {
				if (!current.isEmpty()) {
					groups.add(List.copyOf(current));
					current = new ArrayList<>();
				}
			} else {
				current.add(line);
			}
		}
		if (!current.isEmpty()) {
			groups.add(List.copyOf(current));
		}
		return groups;
	}

	/** Converts a list of same-width strings to a {@link Grid2D} of {@link Character}. */
	private static Grid2D<Character> toGrid(List<String> lines) {
		final int height = lines.size();
		final int width = lines.getFirst().length();
		final List<Character> cells = lines.stream()
				.flatMap(line -> line.chars().mapToObj(c -> Character.valueOf((char) c))).toList();
		return new Grid2D<>(height, width, cells);
	}

	// -------------------------------------------------------------------------
	// BFS helpers
	// -------------------------------------------------------------------------

	/**
	 * BFS from {@code srcIdx} returning the distance to every reachable walkable tile. Crystal cells are impassable;
	 * unreachable tiles keep {@link Integer#MAX_VALUE}.
	 */
	private static int[] bfsDistances(Grid2D<Character> grid, int srcIdx) {
		final int[] dist = new int[grid.height() * grid.width()];
		Arrays.fill(dist, Integer.MAX_VALUE);
		dist[srcIdx] = 0;

		Deque<Integer> queue = new ArrayDeque<>();
		queue.add(Integer.valueOf(srcIdx));

		while (!queue.isEmpty()) {
			int cur = queue.poll().intValue();
			int d = dist[cur];
			for (Move move : Move.values()) {
				int nr = grid.rowOf(cur) + move.dy;
				int nc = grid.colOf(cur) + move.dx;
				if (!grid.inBounds(nr, nc)) {
					continue;
				}
				int next = grid.index(nr, nc);
				if (grid.atIdx(next).charValue() != CRYSTAL && dist[next] == Integer.MAX_VALUE) {
					dist[next] = d + 1;
					queue.add(Integer.valueOf(next));
				}
			}
		}
		return dist;
	}

	/** Flat indices of every cell matching {@code target}. */
	private static int[] indicesOf(Grid2D<Character> grid, char target) {
		return IntStream.range(0, grid.height() * grid.width()).filter(i -> grid.atIdx(i).charValue() == target)
				.toArray();
	}

	// -------------------------------------------------------------------------
	// Part 1 – independent robots, minimum-cost bipartite matching
	// -------------------------------------------------------------------------

	/**
	 * Minimum total steps to send every robot to a distinct shelter when each robot moves independently. Solved via a
	 * BFS cost matrix + branch-and-bound DFS.
	 *
	 * <p>
	 * The matching lower bound equals the optimal dynamic cost: robots can be routed along their shortest paths without
	 * collision (a parked robot sits on a shelter, which no later path needs to cross).
	 */
	private static long minIndependentCost(Grid2D<Character> grid) {
		int[] robots = indicesOf(grid, ROBOT);
		int[] shelters = indicesOf(grid, SHELTER);
		if (robots.length == 0) {
			return 0L;
		}
		int[][] cost = buildCostMatrix(grid, robots, shelters);
		return branchAndBound(cost, new boolean[shelters.length], 0, 0, Integer.MAX_VALUE);
	}

	/** One BFS per robot, reading off distances to every shelter. */
	private static int[][] buildCostMatrix(Grid2D<Character> grid, int[] robots, int[] shelters) {
		return Arrays.stream(robots).mapToObj(robotIdx -> {
			int[] dist = bfsDistances(grid, robotIdx);
			return Arrays.stream(shelters).map(s -> dist[s]).toArray();
		}).toArray(int[][]::new);
	}

	/**
	 * Branch-and-bound DFS over injective robot→shelter assignments. Prunes any partial assignment whose running cost
	 * meets or exceeds the best complete solution found so far. Unreachable pairs (cost == {@link Integer#MAX_VALUE})
	 * are skipped entirely.
	 */
	private static int branchAndBound(int[][] cost, boolean[] taken, int robot, int current, int best) {
		if (robot == cost.length) {
			return Math.min(best, current);
		}
		int actual_best = best;
		for (int shelter = 0; shelter < taken.length; shelter++) {
			if (taken[shelter]) {
				continue;
			}
			int edge = cost[robot][shelter];
			// Skip unreachable pairs; also avoids integer overflow when adding MAX_VALUE
			if (edge == Integer.MAX_VALUE) {
				continue;
			}
			int next = current + edge;
			if (next >= actual_best) {
				// Pruning: already at or above the best known complete cost
				continue;
			}
			taken[shelter] = true;
			actual_best = branchAndBound(cost, taken, robot + 1, next, actual_best);
			taken[shelter] = false;
		}
		return actual_best;
	}

	// -------------------------------------------------------------------------
	// Part 2 – broadcast mode, A* over robot configurations
	// -------------------------------------------------------------------------

	/**
	 * Minimum broadcast instructions to shelter every robot simultaneously.
	 *
	 * <p>
	 * One instruction moves ALL robots in the same direction at once. A robot that cannot step (crystal or contested
	 * tile) stays put. Robots are interchangeable, so the state is the <em>sorted</em> array of robot positions — this
	 * collapses r! orderings of the same physical state into one key.
	 *
	 * <p>
	 * A* heuristic: max nearest-shelter distance across all robots. Admissible because all robots move simultaneously,
	 * so the slowest robot sets the floor.
	 */
	private static long minBroadcastCost(Grid2D<Character> grid) {
		int[] robotIndices = indicesOf(grid, ROBOT);
		int[] shelterIndices = indicesOf(grid, SHELTER);
		if (robotIndices.length == 0) {
			return 0L;
		}

		int[] nearestShelterDist = nearestShelterDistances(grid, shelterIndices);

		boolean[] isShelter = new boolean[grid.height() * grid.width()];
		for (int idx : shelterIndices) {
			isShelter[idx] = true;
		}

		int[] startConfig = robotIndices.clone();
		Arrays.sort(startConfig);

		return aStarBroadcast(grid, startConfig, isShelter, nearestShelterDist);
	}

	/**
	 * Multi-source BFS from all shelters simultaneously. Each cell's value is its distance to the nearest shelter, used
	 * as the A* heuristic.
	 */
	private static int[] nearestShelterDistances(Grid2D<Character> grid, int[] shelterIndices) {
		int[] dist = new int[grid.height() * grid.width()];
		Arrays.fill(dist, Integer.MAX_VALUE);

		Deque<Integer> queue = new ArrayDeque<>();
		for (int idx : shelterIndices) {
			dist[idx] = 0;
			queue.add(Integer.valueOf(idx));
		}

		while (!queue.isEmpty()) {
			int cur = queue.poll().intValue();
			int d = dist[cur];
			for (Move move : Move.values()) {
				int nr = grid.rowOf(cur) + move.dy;
				int nc = grid.colOf(cur) + move.dx;
				if (!grid.inBounds(nr, nc)) {
					continue;
				}
				int next = grid.index(nr, nc);
				if (grid.atIdx(next).charValue() != CRYSTAL && dist[next] == Integer.MAX_VALUE) {
					dist[next] = d + 1;
					queue.add(Integer.valueOf(next));
				}
			}
		}
		return dist;
	}

	/**
	 * A* search over broadcast configurations.
	 *
	 * <p>
	 * Each entry in the priority queue is {@code (f=g+h, g, config)}. Stale entries (where a better path was already
	 * found) are skipped on pop.
	 */
	private static long aStarBroadcast(Grid2D<Character> grid, int[] startConfig, boolean[] isShelter,
			int[] nearestShelterDist) {

		record State(int f, int g, int[] config) {
		}
		PriorityQueue<State> open = new PriorityQueue<>(Comparator.comparingInt(State::f));
		Map<Key, Integer> gBest = new HashMap<>();

		int h0 = heuristic(startConfig, nearestShelterDist);
		open.add(new State(h0, 0, startConfig));
		gBest.put(new Key(startConfig), Integer.valueOf(0));

		while (!open.isEmpty()) {
			State cur = open.poll();
			Key curKey = new Key(cur.config());

			// Skip if a better path to this configuration was already found
			if (cur.g() > gBest.getOrDefault(curKey, Integer.valueOf(Integer.MAX_VALUE)).intValue()) {
				continue;
			}

			if (isGoal(cur.config(), isShelter)) {
				return cur.g();
			}

			int nextG = cur.g() + 1;
			for (Move move : Move.values()) {
				int[] nextConfig = applyBroadcast(cur.config(), move, grid);
				Key nextKey = new Key(nextConfig);
				if (nextG < gBest.getOrDefault(nextKey, Integer.valueOf(Integer.MAX_VALUE)).intValue()) {
					gBest.put(nextKey, Integer.valueOf(nextG));
					open.add(new State(nextG + heuristic(nextConfig, nearestShelterDist), nextG, nextConfig));
				}
			}
		}

		return -1L; // unreachable
	}

	/**
	 * Applies one broadcast instruction to the current configuration.
	 *
	 * <ul>
	 * <li>All robots compute their desired destination simultaneously.</li>
	 * <li>Two robots wanting the same tile both stay (conflict resolution).</li>
	 * <li>A robot that "won" a tile another robot is staying on also stays.</li>
	 * </ul>
	 *
	 * @return new canonical (sorted) configuration
	 */
	private static int[] applyBroadcast(int[] config, Move move, Grid2D<Character> grid) {
		int n = config.length;
		int[] result = new int[n];

		// Desired destination for each robot (or stays if blocked by wall/bounds)
		int[] desired = IntStream.range(0, n).map(i -> {
			int nr = grid.rowOf(config[i]) + move.dy;
			int nc = grid.colOf(config[i]) + move.dx;
			return grid.inBounds(nr, nc) && grid.at(nr, nc).charValue() != CRYSTAL ? grid.index(nr, nc) : config[i];
		}).toArray();

		// Count how many robots want each destination to detect conflicts
		Map<Integer, Integer> wantCount = new HashMap<>();
		for (int d : desired) {
			wantCount.merge(Integer.valueOf(d), Integer.valueOf(1), Integer::sum);
		}

		// A robot moves only if its desired destination is uncontested
		for (int i = 0; i < n; i++) {
			result[i] = wantCount.get(Integer.valueOf(desired[i])).intValue() == 1 ? desired[i] : config[i];
		}

		// Collect positions of robots that are staying (didn't move)
		boolean[] staying = new boolean[grid.height() * grid.width()];
		for (int i = 0; i < n; i++) {
			if (result[i] == config[i]) {
				staying[result[i]] = true;
			}
		}

		// A robot that moved onto a staying robot's tile must also stay
		for (int i = 0; i < n; i++) {
			if (result[i] != config[i] && staying[result[i]]) {
				result[i] = config[i];
			}
		}

		Arrays.sort(result);
		return result;
	}

	/** Admissible A* heuristic: max nearest-shelter distance across all robots. */
	private static int heuristic(int[] config, int[] nearestShelterDist) {
		return Arrays.stream(config).map(i -> nearestShelterDist[i]).max().orElse(0);
	}

	/** True when every robot in the configuration sits on a shelter tile. */
	private static boolean isGoal(int[] config, boolean[] isShelter) {
		for (int idx : config) {
			if (!isShelter[idx]) {
				return false;
			}
		}
		return true;
	}

	// -------------------------------------------------------------------------
	// Value-equality wrapper for int[] configuration keys
	// -------------------------------------------------------------------------

	/** Wraps a sorted int[] for use as a value-equality {@link Map} key. */
	private record Key(int[] tiles) {
		@Override
		public boolean equals(Object o) {
			return o instanceof Key k && Arrays.equals(tiles, k.tiles);
		}

		@Override
		public int hashCode() {
			return Arrays.hashCode(tiles);
		}
	}
}
