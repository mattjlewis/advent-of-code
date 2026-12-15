package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.Move;

public class Day12 extends Day {

	// Door indices used throughout: order matches Move.values() (UP, DOWN, LEFT, RIGHT)
	private static final int DOOR_TOP    = 0;
	private static final int DOOR_BOTTOM = 1;
	private static final int DOOR_LEFT   = 2;
	private static final int DOOR_RIGHT  = 3;
	private static final int DOOR_COUNT  = 4;

	/** Number of recursive expansions the puzzle requests. */
	private static final int EXPANSIONS = 8;

	/**
	 * Sentinel for an unreachable door pair. Must be large enough to survive
	 * addition without overflowing, but small enough that {@code long} arithmetic
	 * never mistakes it for a real distance.
	 */
	private static final long UNREACHABLE = Long.MAX_VALUE / 2;

	// -------------------------------------------------------------------------
	// Room record
	// -------------------------------------------------------------------------

	/**
	 * One room type parsed from the schematic.
	 *
	 * <p>{@code recGrid[r][c]} names the sub-room type at that cell.
	 * {@code munGrid[r][c]} is {@code true} when that cell is walkable floor ('.').
	 */
	private record Room(char name, int size, char[][] recGrid, boolean[][] munGrid) {}

	// -------------------------------------------------------------------------
	// Framework entry points
	// -------------------------------------------------------------------------

	public static void main(String[] args) {
		new Day12().run();
	}

	@Override
	public String name() {
		return "Unfathomable Workshop";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final List<Room> rooms = parseRooms(input);

		// Level 0: BFS inside each mundane room to get the 4×4 door-to-door distances
		Map<Character, long[][]> distMaps = computeMundaneDistMaps(rooms);

		// Lift the model by EXPANSIONS + 1 levels (level 0 is mundane; level 9 is the final)
		for (int level = 0; level < EXPANSIONS + 1; level++) {
			distMaps = stepLevel(rooms, distMaps);
		}

		// Answer is the left-to-right distance of the top-level room 'T'
		final long[][] tDists = distMaps.get(Character.valueOf('T'));
		final long answer = tDists[DOOR_LEFT][DOOR_RIGHT];
		return answer >= UNREACHABLE ? "-1" : Long.toString(answer);
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Day.NOT_APPLICABLE;
	}

	// -------------------------------------------------------------------------
	// Input parsing
	// -------------------------------------------------------------------------

	/** Header pattern: {@code Room "X":} */
	private static final Pattern ROOM_HEADER = Pattern.compile("Room \"(.)\":");

	/**
	 * Parses all room definitions from the input file.
	 *
	 * <p>Each room block is: one header line, then {@code n} lines of the
	 * recursive grid, then {@code n} lines of the mundane grid.
	 */
	private static List<Room> parseRooms(final Path input) throws IOException {
		final List<String> lines = Files.readAllLines(input);
		final List<String> nonBlank = lines.stream().filter(l -> !l.isBlank()).toList();

		// Find all header positions, then slice each block
		final List<Integer> headerPositions = IntStream.range(0, nonBlank.size())
				.filter(i -> ROOM_HEADER.matcher(nonBlank.get(i)).matches())
				.boxed()
				.toList();

		return headerPositions.stream().map(start -> {
			final Matcher m = ROOM_HEADER.matcher(nonBlank.get(start));
			m.matches();
			final char name = m.group(1).charAt(0);
			final int n = nonBlank.get(start + 1).length();
			final char[][] recGrid = new char[n][n];
			final boolean[][] munGrid = new boolean[n][n];
			for (int r = 0; r < n; r++) {
				final String recLine = nonBlank.get(start + 1 + r);
				final String munLine = nonBlank.get(start + 1 + n + r);
				for (int c = 0; c < n; c++) {
					recGrid[r][c] = recLine.charAt(c);
					munGrid[r][c] = munLine.charAt(c) == '.';
				}
			}
			return new Room(name, n, recGrid, munGrid);
		}).toList();
	}

	// -------------------------------------------------------------------------
	// Door geometry
	// -------------------------------------------------------------------------

	/**
	 * Returns the flat cell index (row * n + col) of the centre door on the
	 * given wall of an {@code n × n} room.
	 *
	 * <p>All four doors are always at position {@code n / 2} along their wall.
	 */
	private static int doorCell(final int n, final int door) {
		final int mid = n / 2;
		return switch (door) {
			case DOOR_TOP    -> mid;                      // row 0,   col mid
			case DOOR_BOTTOM -> (n - 1) * n + mid;       // row n-1, col mid
			case DOOR_LEFT   -> mid * n;                  // row mid, col 0
			default          -> mid * n + (n - 1);       // row mid, col n-1
		};
	}

	// -------------------------------------------------------------------------
	// Level 0: BFS inside the mundane grid
	// -------------------------------------------------------------------------

	/**
	 * Computes a 4×4 door-to-door distance table for every room using BFS on
	 * its mundane (non-recursive) grid.
	 *
	 * <p>{@code dist[d1][d2]} is the shortest path from door {@code d1} to door
	 * {@code d2}; {@link #UNREACHABLE} means no path exists.
	 */
	private static Map<Character, long[][]> computeMundaneDistMaps(final List<Room> rooms) {
		final Map<Character, long[][]> result = new HashMap<>();
		for (final Room room : rooms) {
			result.put(Character.valueOf(room.name()), mundaneDistMap(room));
		}
		return result;
	}

	/** BFS from each of the four doors within the mundane grid. */
	private static long[][] mundaneDistMap(final Room room) {
		final int n = room.size();
		final long[][] dists = new long[DOOR_COUNT][DOOR_COUNT];
		for (final long[] row : dists) {
			Arrays.fill(row, UNREACHABLE);
		}

		for (int srcDoor = 0; srcDoor < DOOR_COUNT; srcDoor++) {
			final int[] bfsDist = bfsFromCell(room.munGrid(), n, doorCell(n, srcDoor));
			for (int dstDoor = 0; dstDoor < DOOR_COUNT; dstDoor++) {
				if (dstDoor != srcDoor) {
					final int d = bfsDist[doorCell(n, dstDoor)];
					dists[srcDoor][dstDoor] = (d == -1) ? UNREACHABLE : (long) d;
				}
			}
		}
		return dists;
	}

	/**
	 * BFS on the {@code n × n} boolean walkability grid starting from
	 * {@code srcIdx}. Returns the distance array; -1 means unreachable.
	 */
	private static int[] bfsFromCell(final boolean[][] walkable, final int n, final int srcIdx) {
		final int[] dist = new int[n * n];
		Arrays.fill(dist, -1);
		dist[srcIdx] = 0;

		final Deque<Integer> queue = new ArrayDeque<>();
		queue.add(Integer.valueOf(srcIdx));

		while (!queue.isEmpty()) {
			final int cur = queue.poll().intValue();
			final int row = cur / n;
			final int col = cur % n;
			final int d   = dist[cur];

			for (final Move move : Move.values()) {
				final int nr = row + move.dy;
				final int nc = col + move.dx;
				if (nr < 0 || nr >= n || nc < 0 || nc >= n) {
					continue;
				}
				final int next = nr * n + nc;
				if (walkable[nr][nc] && dist[next] == -1) {
					dist[next] = d + 1;
					queue.add(Integer.valueOf(next));
				}
			}
		}
		return dist;
	}

	// -------------------------------------------------------------------------
	// Level k → k+1: Dijkstra over the recursive room grid
	// -------------------------------------------------------------------------

	/**
	 * Advances every room's 4×4 door-to-door distance map by one recursion
	 * level.
	 *
	 * <p>At each level a room's {@code n × n} recursive grid is treated as a
	 * graph whose nodes are {@code (cellIdx, door)} pairs, encoded as
	 * {@code cellIdx * 4 + door}. Edge weights come from two sources:
	 * <ul>
	 *   <li><em>Internal edges</em>: within a sub-room, weighted by the
	 *       sub-room's level-(k) distance map.</li>
	 *   <li><em>Crossing edges</em>: between adjacent sub-rooms through their
	 *       shared centre-door opening, each costing exactly 1.</li>
	 * </ul>
	 */
	private static Map<Character, long[][]> stepLevel(
			final List<Room> rooms,
			final Map<Character, long[][]> prevDists) {

		final Map<Character, long[][]> result = new HashMap<>();
		for (final Room room : rooms) {
			result.put(Character.valueOf(room.name()), stepRoom(room, prevDists));
		}
		return result;
	}

	/**
	 * Runs Dijkstra from each of the four outer centre doors for a single room
	 * and returns the resulting 4×4 distance table.
	 */
	private static long[][] stepRoom(final Room room, final Map<Character, long[][]> prevDists) {
		final int n = room.size();
		final long[][] result = new long[DOOR_COUNT][DOOR_COUNT];
		for (final long[] row : result) {
			Arrays.fill(row, UNREACHABLE);
		}

		for (int srcDoor = 0; srcDoor < DOOR_COUNT; srcDoor++) {
			// Start node: outer centre door of the whole room
			final int startNode = doorCell(n, srcDoor) * DOOR_COUNT + srcDoor;
			final long[] best = dijkstra(room, prevDists, n, startNode);

			for (int dstDoor = 0; dstDoor < DOOR_COUNT; dstDoor++) {
				if (dstDoor != srcDoor) {
					final int targetNode = doorCell(n, dstDoor) * DOOR_COUNT + dstDoor;
					final long d = best[targetNode];
					result[srcDoor][dstDoor] = (d >= UNREACHABLE) ? UNREACHABLE : d;
				}
			}
		}
		return result;
	}

	/**
	 * Dijkstra from {@code startNode} over the room's recursive-grid graph.
	 *
	 * <p>Nodes are encoded as {@code cellIdx * DOOR_COUNT + door}.
	 * Returns the shortest-distance array; entries equal to {@link #UNREACHABLE}
	 * mean no path was found.
	 *
	 * <p>All costs are {@code long} to handle the exponential growth of distances
	 * across recursive levels (level-9 distances exceed {@link Integer#MAX_VALUE}).
	 */
	private static long[] dijkstra(
			final Room room,
			final Map<Character, long[][]> prevDists,
			final int n,
			final int startNode) {

		final int nodeCount = n * n * DOOR_COUNT;
		final long[] best = new long[nodeCount];
		Arrays.fill(best, UNREACHABLE);
		best[startNode] = 0L;

		// PriorityQueue entries: long[] {cost, node}
		final PriorityQueue<long[]> pq = new PriorityQueue<>(
				(final long[] a, final long[] b) -> Long.compare(a[0], b[0]));
		pq.add(new long[] { 0L, startNode });

		while (!pq.isEmpty()) {
			final long[] entry = pq.poll();
			final long cost    = entry[0];
			final int node     = (int) entry[1];

			if (cost > best[node]) {
				// Stale entry; skip
				continue;
			}

			final int cellIdx  = node / DOOR_COUNT;
			final int inDoor   = node % DOOR_COUNT;
			final int row      = cellIdx / n;
			final int col      = cellIdx % n;
			final char subType = room.recGrid()[row][col];
			final long[][] subDists = prevDists.get(Character.valueOf(subType));

			// --- Internal edges: traverse within the sub-room to reach other doors ---
			for (int outDoor = 0; outDoor < DOOR_COUNT; outDoor++) {
				if (outDoor == inDoor) {
					continue;
				}
				final long subDist = (subDists == null) ? UNREACHABLE : subDists[inDoor][outDoor];
				if (subDist >= UNREACHABLE) {
					continue;
				}
				relaxEdge(cellIdx * DOOR_COUNT + outDoor, cost + subDist, best, pq);
			}

			// --- Crossing edge: exit through inDoor into the adjacent sub-room ---
			// Exiting through door d enters the neighbouring cell through d's opposite door.
			final int[] neighbour = crossingNeighbour(row, col, inDoor, n);
			if (neighbour != null) {
				final int nCellIdx  = neighbour[0] * n + neighbour[1];
				final int entryDoor = neighbour[2];
				relaxEdge(nCellIdx * DOOR_COUNT + entryDoor, cost + 1L, best, pq);
			}
		}

		return best;
	}

	/**
	 * Computes the row, col, and entry door of the adjacent sub-room reached
	 * by exiting through {@code door} of cell {@code (row, col)}.
	 *
	 * <p>Returns {@code null} when the door faces the boundary of the room grid.
	 */
	private static int[] crossingNeighbour(final int row, final int col, final int door, final int n) {
		return switch (door) {
			case DOOR_TOP    -> row > 0     ? new int[] { row - 1, col, DOOR_BOTTOM } : null;
			case DOOR_BOTTOM -> row < n - 1 ? new int[] { row + 1, col, DOOR_TOP    } : null;
			case DOOR_LEFT   -> col > 0     ? new int[] { row, col - 1, DOOR_RIGHT  } : null;
			default          -> col < n - 1 ? new int[] { row, col + 1, DOOR_LEFT   } : null;
		};
	}

	/** Relaxes an edge to {@code node} with new cost {@code newCost}. */
	private static void relaxEdge(
			final int node,
			final long newCost,
			final long[] best,
			final PriorityQueue<long[]> pq) {

		if (newCost < best[node]) {
			best[node] = newCost;
			pq.add(new long[] { newCost, (long) node });
		}
	}
}
