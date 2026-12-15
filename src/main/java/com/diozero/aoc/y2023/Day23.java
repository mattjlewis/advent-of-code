package com.diozero.aoc.y2023;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.tinylog.Logger;

import com.diozero.aoc.Day;
import com.diozero.aoc.algorithm.Graph;
import com.diozero.aoc.algorithm.GraphNode;
import com.diozero.aoc.geometry.Point2D;
import com.diozero.aoc.util.TextParser;

public class Day23 extends Day {
	private static final char WALL = TextParser.SET_CHAR;
	private static final char GROUND = TextParser.UNSET_CHAR;
	private static final char SLOPE_RIGHT = '>';
	private static final char SLOPE_LEFT = '<';
	private static final char SLOPE_UP = '^';
	private static final char SLOPE_DOWN = 'v';

	public static void main(String[] args) {
		new Day23().run();
	}

	@Override
	public String name() {
		return "A Long Walk";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final Day23.Maze maze = Day23.load(input, true);
		return Integer.toString(maze.graph().longestPath(maze.start(), maze.end()));
	}

	@Override
	public String part2(final Path input) throws IOException {
		final Day23.Maze maze = Day23.load(input, false);
		return Integer.toString(maze.graph().longestPath(maze.start(), maze.end()));
	}

	static Maze load(Path input, boolean slipperySlopes) throws IOException {
		final long start_ms = System.currentTimeMillis();

		final char[][] maze = TextParser.loadCharMatrix(input);
		final int width = maze[0].length;
		final int height = maze.length;
		final int cell_count = width * height;
		final int[][] next = new int[cell_count][4];
		final int[] outgoing_count = new int[cell_count];
		final int[] incoming_count = new int[cell_count];
		final int[] dx = { 1, -1, 0, 0 };
		final int[] dy = { 0, 0, -1, 1 };
		int startId = -1;
		int endId = -1;

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				if (maze[y][x] == WALL) {
					continue;
				}

				final int id = y * width + x;
				if (y == 0) {
					startId = id;
				} else if (y == height - 1) {
					endId = id;
				}

				for (int direction = 0; direction < dx.length; direction++) {
					final int nx = x + dx[direction];
					final int ny = y + dy[direction];
					if (nx < 0 || nx >= width || ny < 0 || ny >= height || maze[ny][nx] == WALL) {
						continue;
					}
					if (slipperySlopes && (!allows(maze[y][x], dx[direction], dy[direction])
							|| !allows(maze[ny][nx], dx[direction], dy[direction]))) {
						continue;
					}

					final int neighbourId = ny * width + nx;
					next[id][outgoing_count[id]++] = neighbourId;
					incoming_count[neighbourId]++;
				}
			}
		}

		if (startId == -1 || endId == -1) {
			throw new IllegalStateException();
		}

		final Graph<Integer, Point2D> graph = new Graph<>();
		final Map<Integer, GraphNode<Integer, Point2D>> junctions = new HashMap<>();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				if (maze[y][x] == WALL) {
					continue;
				}
				final int id = y * width + x;
				final boolean junction = id == startId || id == endId
						|| (slipperySlopes && (incoming_count[id] != 1 || outgoing_count[id] != 1))
						|| (!slipperySlopes && outgoing_count[id] != 2);
				if (junction) {
					final GraphNode<Integer, Point2D> node = graph.getOrPut(Integer.valueOf(id), new Point2D(x, y));
					junctions.put(Integer.valueOf(id), node);
				}
			}
		}

		final int[] trace_stamp = new int[cell_count];
		int stamp = 0;
		for (GraphNode<Integer, Point2D> source : junctions.values()) {
			for (int i = 0; i < outgoing_count[source.id().intValue()]; i++) {
				int previous = source.id().intValue();
				int cell = next[source.id().intValue()][i];
				int distance = 1;
				stamp++;
				while (!junctions.containsKey(Integer.valueOf(cell)) && trace_stamp[cell] != stamp) {
					trace_stamp[cell] = stamp;
					final int following;
					if (slipperySlopes) {
						following = next[cell][0];
					} else {
						following = next[cell][0] == previous ? next[cell][1] : next[cell][0];
					}
					previous = cell;
					cell = following;
					distance++;
				}
				final GraphNode<Integer, Point2D> destination = junctions.get(Integer.valueOf(cell));
				if (destination != null) {
					source.addNeighbour(destination, distance);
				}
			}
		}

		final GraphNode<Integer, Point2D> start = junctions.get(Integer.valueOf(startId));
		final GraphNode<Integer, Point2D> end = junctions.get(Integer.valueOf(endId));

		final long duration_ms = System.currentTimeMillis() - start_ms;
		Logger.debug("load took {}ms", Long.valueOf(duration_ms));

		return new Maze(maze, graph, start, end);
	}

	private static boolean allows(char tile, int dx, int dy) {
		return tile == GROUND || tile == SLOPE_RIGHT && dx > 0 || tile == SLOPE_LEFT && dx < 0
				|| tile == SLOPE_UP && dy < 0 || tile == SLOPE_DOWN && dy > 0;
	}

	private static record Maze(char[][] grid, Graph<Integer, Point2D> graph, GraphNode<Integer, Point2D> start,
			GraphNode<Integer, Point2D> end) {
	}
}
