package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.diozero.aoc.Day;

public class Day4 extends Day {
	private static final char UNKNOWN = '?';
	/**
	 * Same six colours as the printer, one bit each so a slot can hold a set of
	 * colours.
	 */
	private static final String COLOURS = "roygbv";

	/**
	 * A readable cell. {@code bit} is a single colour flag; {@code ?} cells are
	 * omitted because they never constrain an instruction.
	 */
	private record Known(int position, int bit) {
	}

	public static void main(String[] args) {
		new Day4().run();
	}

	@Override
	public String name() {
		return "Perilous Pier";
	}

	@Override
	public String part1(final Path input) throws IOException {
		// Each line is one barcode. Sum the shortest instruction list for each.
		return Long.toString(Files.lines(input).mapToLong(Day4::fewestInstructions).sum());
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Integer
				.toString(fewestInstructions(Files.lines(input).collect(Collectors.joining())));
	}

	/**
	 * Shortest instruction list whose repetition matches every known colour.
	 *
	 * Instruction {@code i % period} prints position {@code i}. A period works when
	 * each residue class contains at most one known colour. Trying colour strings
	 * would be exponential; searching periods from the distinct-colour lower bound
	 * is enough, because a valid period's multiples are also valid and length
	 * itself always is.
	 */
	private static int fewestInstructions(final String barcode) {
		final List<Known> known = IntStream.range(0, barcode.length())
				.filter(i -> barcode.charAt(i) != UNKNOWN)
				.mapToObj(i -> new Known(i, colourBit(barcode.charAt(i)))).toList();

		// Distinct colours need distinct instructions. A fully unknown barcode still
		// needs one.
		final int lower_bound = Math.max(1,
				(int) known.stream().map(Known::bit).distinct().count());
		return IntStream.rangeClosed(lower_bound, Math.max(lower_bound, barcode.length()))
				.filter(candidate -> fits(known, candidate)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException(
						"No period for barcode of length " + barcode.length()));
	}

	private static boolean fits(final List<Known> known, final int period) {
		final int[] slot_colours = new int[period];
		for (final Known cell : known) {
			final int slot = cell.position() % period;
			final int merged = slot_colours[slot] | cell.bit();
			// Two different colour bits in one slot means the repeated instruction cannot
			// match both.
			if (Integer.bitCount(merged) > 1) {
				return false;
			}
			slot_colours[slot] = merged;
		}
		return true;
	}

	private static int colourBit(final char colour) {
		final int index = COLOURS.indexOf(colour);
		if (index < 0) {
			throw new IllegalArgumentException("Unknown colour: " + colour);
		}
		return 1 << index;
	}
}
