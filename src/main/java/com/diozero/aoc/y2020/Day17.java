package com.diozero.aoc.y2020;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.TextParser;

public class Day17 extends Day {
	private static final int CYCLES = 6;

	public static void main(String[] args) {
		new Day17().run();
	}

	@Override
	public String name() {
		return "Conway Cubes";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Integer.toString(simulate(input, false));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Integer.toString(simulate(input, true));
	}

	private static int simulate(final Path input, final boolean fourDimensional) throws IOException {
		final List<String> lines = Files.readAllLines(input);
		final int height = lines.size();
		final int width = lines.getFirst().length();

		// Pad by CYCLES + 1 on each expanding side so neighbour scattering never needs bounds checks
		final int pad = CYCLES + 1;
		final int sizeX = width + 2 * pad;
		final int sizeY = height + 2 * pad;
		final int sizeZ = 1 + 2 * pad;
		final int sizeW = fourDimensional ? 1 + 2 * pad : 1;

		final int strideY = sizeX;
		final int strideZ = sizeX * sizeY;
		final int strideW = strideZ * sizeZ;
		final int totalSize = strideW * sizeW;

		final int[] neighbourOffsets = buildNeighbourOffsets(strideY, strideZ, strideW, fourDimensional);

		final boolean[] active = new boolean[totalSize];
		final byte[] counts = new byte[totalSize];
		int[] activeCells = new int[totalSize];
		int[] nextActiveCells = new int[totalSize];
		final int[] touched = new int[totalSize];

		int activeCount = loadInitialActive(lines, pad, fourDimensional ? pad : 0, strideY, strideZ, strideW,
				active, activeCells);

		for (int cycle = 0; cycle < CYCLES; cycle++) {
			final int touchedCount = scatterNeighbours(activeCells, activeCount, neighbourOffsets, counts, touched);
			final int nextCount = collectNextActive(touched, touchedCount, active, counts, nextActiveCells);

			clearActive(activeCells, activeCount, active);
			setActive(nextActiveCells, nextCount, active);

			final int[] swap = activeCells;
			activeCells = nextActiveCells;
			nextActiveCells = swap;
			activeCount = nextCount;
		}

		return activeCount;
	}

	private static int[] buildNeighbourOffsets(final int strideY, final int strideZ, final int strideW,
			final boolean fourDimensional) {
		final int minW = fourDimensional ? -1 : 0;
		final int maxW = fourDimensional ? 1 : 0;
		final int[] offsets = new int[fourDimensional ? 80 : 26];
		int index = 0;

		for (int dw = minW; dw <= maxW; dw++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dx = -1; dx <= 1; dx++) {
						if (dx == 0 && dy == 0 && dz == 0 && dw == 0) {
							continue;
						}
						offsets[index++] = dx + dy * strideY + dz * strideZ + dw * strideW;
					}
				}
			}
		}
		return offsets;
	}

	private static int loadInitialActive(final List<String> lines, final int originOffset, final int originW,
			final int strideY, final int strideZ, final int strideW, final boolean[] active, final int[] activeCells) {
		final int baseZW = originOffset * strideZ + originW * strideW;
		int count = 0;
		for (int y = 0; y < lines.size(); y++) {
			final String line = lines.get(y);
			final int rowBase = baseZW + (originOffset + y) * strideY + originOffset;
			for (int x = 0; x < line.length(); x++) {
				if (line.charAt(x) == TextParser.SET_CHAR) {
					final int idx = rowBase + x;
					active[idx] = true;
					activeCells[count++] = idx;
				}
			}
		}
		return count;
	}

	private static int scatterNeighbours(final int[] activeCells, final int activeCount, final int[] offsets,
			final byte[] counts, final int[] touched) {
		int touchedCount = 0;
		for (int i = 0; i < activeCount; i++) {
			final int cell = activeCells[i];
			for (final int offset : offsets) {
				final int neighbour = cell + offset;
				// Record each cell once on its first neighbour hit to avoid scanning the full 4D array
				if (counts[neighbour]++ == 0) {
					touched[touchedCount++] = neighbour;
				}
			}
		}
		return touchedCount;
	}

	private static int collectNextActive(final int[] touched, final int touchedCount, final boolean[] active,
			final byte[] counts, final int[] nextActiveCells) {
		int nextCount = 0;
		for (int i = 0; i < touchedCount; i++) {
			final int cell = touched[i];
			final byte count = counts[cell];
			counts[cell] = 0;
			if (count == 3 || (count == 2 && active[cell])) {
				nextActiveCells[nextCount++] = cell;
			}
		}
		return nextCount;
	}

	private static void clearActive(final int[] cells, final int count, final boolean[] active) {
		for (int i = 0; i < count; i++) {
			active[cells[i]] = false;
		}
	}

	private static void setActive(final int[] cells, final int count, final boolean[] active) {
		for (int i = 0; i < count; i++) {
			active[cells[i]] = true;
		}
	}
}
