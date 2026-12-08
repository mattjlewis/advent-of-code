package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.diozero.aoc.Day;

public class Day2 extends Day {
	private static final String CYCLE = "roygbv";
	private static final int RING_SIZE = CYCLE.length();

	private record State(Integer pos, long distance) {
		public int stepDistance(Integer targetPos) {
			return ((targetPos.intValue() - pos.intValue() - 1 + RING_SIZE) % RING_SIZE) + 1;
		}

		public static State next(State state, Integer targetPos) {
			return new State(targetPos, state.distance + state.stepDistance(targetPos));
		}

		public static State next(State state, Map.Entry<Integer, Long> entry) {
			final Integer target = entry.getKey();
			final Long count = entry.getValue();
			final long first_move = state.stepDistance(target);
			final long same_colour_repeats = (count.longValue() - 1) * RING_SIZE;

			return new State(target, state.distance() + first_move + same_colour_repeats);
		}
	}

	private static int colourIndex(int ch) {
		final int idx = CYCLE.indexOf(ch);
		if (idx < 0) {
			throw new IllegalArgumentException("Unknown colour: " + ch);
		}
		return idx;
	}

	public static void main(String[] args) {
		new Day2().run();
	}

	@Override
	public String name() {
		return "Fulminating Farmland";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Long.toString(Files.lines(input).findFirst().orElseThrow().chars().map(Day2::colourIndex).boxed()
				.reduce(new State(Integer.valueOf(0), 0L), State::next, (_, _) -> {
					throw new UnsupportedOperationException("Sequential reduction only");
				}).distance());
	}

	@Override
	public String part2(final Path input) throws IOException {
		final Map<Integer, Long> counts_by_colour = Files.lines(input).findFirst().orElseThrow().chars()
				.map(Day2::colourIndex).boxed()
				.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

		// Start with index 0 ('r') if present (each 'r' advances a full 6 steps from pos 0),
		// then visit all remaining present colours in descending index order (5 -> 4 -> 3 -> 2 -> 1).
		final Comparator<Integer> optimal_block_order = Comparator
				.<Integer, Boolean>comparing(idx -> Boolean.valueOf(idx.intValue() != 0))
				.thenComparing(Comparator.reverseOrder());

		// Ordering non-zero colours by descending index (starting at 0 -> 5 -> 4 -> 3 -> 2 -> 1) maximises each
		// transition jump, while repeated occurrences of the same colour each add 6.
		final List<Map.Entry<Integer, Long>> ordered_blocks = counts_by_colour.entrySet().stream()
				.filter(e -> e.getValue().longValue() > 0)
				.sorted(Map.Entry.<Integer, Long>comparingByKey(optimal_block_order)).toList();

		return Long.toString(ordered_blocks.stream().reduce(new State(Integer.valueOf(0), 0L), State::next, (_, _) -> {
			throw new UnsupportedOperationException("Sequential reduction only");
		}).distance());
	}
}
