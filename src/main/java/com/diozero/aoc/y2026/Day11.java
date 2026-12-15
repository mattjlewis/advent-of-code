package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.diozero.aoc.Day;

public class Day11 extends Day {
	/** Comparison operator used in conditional instructions. */
	private enum CompareOp {
		LESS_THAN, GREATER_THAN;

		public static CompareOp of(String symbol) {
			return switch (symbol) {
			case ">" -> GREATER_THAN;
			case "<" -> LESS_THAN;
			default -> throw new IllegalArgumentException("Invalid comparator '" + symbol + "'");
			};
		}
	}

	private record Condition(CompareOp op, long value) {
		public boolean test(long acc) {
			return switch (op) {
			case GREATER_THAN -> acc > value;
			case LESS_THAN -> acc < value;
			};
		}
	}

	private enum Operator {
		ADD, SUBTRACT;
	}

	private record Instruction(Operator op, long amount, Optional<Condition> condition) {
		private static final Pattern ADD_PATTERN = Pattern.compile("acc = acc \\+ (-?\\d+)( if acc ([<>]) (-?\\d+))?");
		private static final Pattern SUBTRACT_PATTERN = Pattern
				.compile("acc = (-?\\d+) - acc( if acc ([<>]) (-?\\d+))?");

		public static Instruction parse(String line) {
			Matcher m = ADD_PATTERN.matcher(line);
			if (m.matches()) {
				return new Instruction(Operator.ADD, Long.parseLong(m.group(1)), parseCondition(m));
			}
			m = SUBTRACT_PATTERN.matcher(line);
			if (!m.matches()) {
				throw new IllegalArgumentException("Invalid line '" + line + "'");
			}
			return new Instruction(Operator.SUBTRACT, Long.parseLong(m.group(1)), parseCondition(m));
		}

		private static Optional<Condition> parseCondition(Matcher m) {
			if (m.group(2) == null) {
				return Optional.empty();
			}
			return Optional.of(new Condition(CompareOp.of(m.group(3)), Long.parseLong(m.group(4))));
		}

		/** Applies this instruction to {@code acc}, respecting any guard condition. */
		public long execute(long acc) {
			if (condition.map(c -> Boolean.valueOf(c.test(acc))).orElse(Boolean.TRUE).booleanValue()) {
				return switch (op) {
				case ADD -> acc + amount;
				case SUBTRACT -> amount - acc;
				};
			}
			return acc;
		}

		/**
		 * Inverts this instruction over a closed interval {@code [lo, hi]}, returning the list of input intervals that
		 * map into outputs within that range.
		 *
		 * <p>
		 * A conditional instruction partitions its domain at the condition boundary, applying the arithmetic to one
		 * side and passing the other through unchanged. Inverting over an output interval therefore splits it at that
		 * boundary and reverse-maps each piece independently.
		 */
		public List<LongInterval> invert(LongInterval out) {
			List<LongInterval> result = new ArrayList<>();

			if (condition.isEmpty()) {
				// Unconditional: the full output interval maps from one input interval
				reverseArithmetic(out).ifPresent(result::add);
				return result;
			}

			Condition cond = condition.get();

			// The condition boundary splits the integer line into a "taken" half and
			// a "not-taken" half (both expressed as input intervals):
			// LESS_THAN v: taken = (-∞, v-1], not-taken = [v, +∞)
			// GREATER_THAN v: taken = [v+1, +∞), not-taken = (-∞, v]
			LongInterval takenInput = switch (cond.op()) {
			case LESS_THAN -> new LongInterval(Long.MIN_VALUE, cond.value() - 1);
			case GREATER_THAN -> new LongInterval(cond.value() + 1, Long.MAX_VALUE);
			};
			LongInterval notTakenInput = takenInput.complement();

			// Branch-taken: reverse the arithmetic, then restrict to inputs where condition held
			reverseArithmetic(out).flatMap(inv -> inv.intersect(takenInput)).ifPresent(result::add);

			// Branch-not-taken: input == output (identity), restricted to where condition was false
			out.intersect(notTakenInput).ifPresent(result::add);

			return result;
		}

		/**
		 * Reverses the arithmetic of this instruction over an output interval.
		 * <ul>
		 * <li>ADD: output = input + amount → input = output - amount (order preserved)
		 * <li>SUBTRACT: output = amount - input → input = amount - output (order reversed)
		 * </ul>
		 */
		private Optional<LongInterval> reverseArithmetic(LongInterval out) {
			return switch (op) {
			case ADD -> Optional.of(new LongInterval(out.lo() - amount, out.hi() - amount));
			// SUBTRACT reverses orientation: low output came from high input
			case SUBTRACT -> Optional.of(new LongInterval(amount - out.hi(), amount - out.lo()));
			};
		}
	}

	/**
	 * A closed integer interval {@code [lo, hi]}.
	 *
	 * <p>
	 * Uses {@link Long#MIN_VALUE} / {@link Long#MAX_VALUE} as sentinel bounds to represent half-open ends of the
	 * integer line.
	 */
	private record LongInterval(long lo, long hi) implements Comparable<LongInterval> {
		/** Number of integers in this interval (clamped for unbounded ranges). */
		public long count() {
			if (lo == Long.MIN_VALUE || hi == Long.MAX_VALUE) {
				return Long.MAX_VALUE; // effectively unbounded; should not appear in the final answer
			}
			return hi - lo + 1;
		}

		/** Intersection with another interval, or empty when disjoint. */
		public Optional<LongInterval> intersect(LongInterval other) {
			long newLo = Math.max(lo, other.lo);
			long newHi = Math.min(hi, other.hi);
			return newLo <= newHi ? Optional.of(new LongInterval(newLo, newHi)) : Optional.empty();
		}

		/**
		 * The complement as a contiguous range on the other side of the integer line. Only valid for half-line
		 * intervals (one bound is MIN/MAX_VALUE).
		 */
		public LongInterval complement() {
			if (lo == Long.MIN_VALUE) {
				return new LongInterval(hi + 1, Long.MAX_VALUE);
			}
			return new LongInterval(Long.MIN_VALUE, lo - 1);
		}

		@Override
		public int compareTo(LongInterval other) {
			int c = Long.compare(lo, other.lo);
			return c != 0 ? c : Long.compare(hi, other.hi);
		}
	}

	/**
	 * Sorts and merges adjacent or overlapping intervals, keeping the list compact. Without merging, each conditional
	 * instruction can double the interval count, leading to exponential blowup over many instructions.
	 */
	private static List<LongInterval> mergeIntervals(List<LongInterval> intervals) {
		if (intervals.size() <= 1) {
			return intervals;
		}
		List<LongInterval> sorted = intervals.stream().sorted().toList();
		List<LongInterval> merged = new ArrayList<>();
		LongInterval current = sorted.getFirst();

		for (int i = 1; i < sorted.size(); i++) {
			LongInterval next = sorted.get(i);
			// Adjacent (hi + 1 == next.lo) or overlapping intervals are merged
			if (next.lo() <= current.hi() + 1) {
				current = new LongInterval(current.lo(), Math.max(current.hi(), next.hi()));
			} else {
				merged.add(current);
				current = next;
			}
		}
		merged.add(current);
		return merged;
	}

	public static void main(String[] args) {
		new Day11().run();
	}

	@Override
	public String name() {
		return "Sprawling Warehouse";
	}

	/**
	 * Part 1: run the logistics program starting from acc = 2026 and return the final accumulator value (the location
	 * ID of the hard-copy of pi).
	 */
	@Override
	public String part1(final Path input) throws IOException {
		long acc = 2026L;
		for (Instruction instruction : loadInstructions(input)) {
			acc = instruction.execute(acc);
		}
		return Long.toString(acc);
	}

	/**
	 * Part 2: count every integer location ID that produces item number 2026.
	 *
	 * <p>
	 * Works backwards from the single-point target interval {@code [2026, 2026]}, inverting each instruction in
	 * reverse. Each inversion maps an output interval to the input interval(s) that produce it, splitting at the
	 * condition boundary when a guard is present. The set of live intervals grows by at most one per instruction, so it
	 * stays bounded at O(n) for n instructions regardless of the magnitude of the values involved.
	 */
	@Override
	public String part2(final Path input) throws IOException {
		List<Instruction> instructions = loadInstructions(input);

		List<LongInterval> reachable = new ArrayList<>();
		reachable.add(new LongInterval(2026L, 2026L));

		for (int i = instructions.size() - 1; i >= 0; i--) {
			Instruction instruction = instructions.get(i);
			List<LongInterval> inputs = new ArrayList<>();
			for (LongInterval interval : reachable) {
				inputs.addAll(instruction.invert(interval));
			}
			// Merge adjacent/overlapping intervals after each step to prevent
			// exponential growth: each conditional can otherwise double the count.
			reachable = mergeIntervals(inputs);
		}

		long total = reachable.stream().mapToLong(LongInterval::count).sum();
		return Long.toString(total);
	}

	private static List<Instruction> loadInstructions(Path input) throws IOException {
		return Files.lines(input).map(Instruction::parse).toList();
	}
}
