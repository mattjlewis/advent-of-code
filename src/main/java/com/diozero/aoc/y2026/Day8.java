package com.diozero.aoc.y2026;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.LongStream;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.MathUtils;

public class Day8 extends Day {
	private static final long PART2_OFFSET = 100_000_000_000_000L;
	private static final Pattern INPUT_PATTERN = Pattern
			.compile("Seed:\\s*(\\w+)\\s+Password start:\\s*(\\d+)\\s+Password length:\\s*(\\d+)");

	private record Parameters(String seed, long start, int length) {
		static Parameters parse(final Path input) throws IOException {
			final String content = Files.readString(input).trim();
			final Matcher matcher = INPUT_PATTERN.matcher(content);
			if (!matcher.matches()) {
				throw new IllegalArgumentException("Unrecognized input format");
			}
			return new Parameters(matcher.group(1), Long.parseLong(matcher.group(2)),
					Integer.parseInt(matcher.group(3)));
		}

		Parameters withStartOffset(final long offset) {
			return new Parameters(seed, start + offset, length);
		}
	}

	public static void main(String[] args) {
		new Day8().run();
	}

	/**
	 * Resolves the character at a 1-based position without materializing the extended string.
	 */
	private static char charAt(final String seed, final long index) {
		final int seedLength = seed.length();
		if (index <= seedLength) {
			return seed.charAt((int) (index - 1));
		}

		final long step = findStep(index - seedLength);
		final long prevLength = seedLength + MathUtils.triangular(step - 1);
		final long offset = index - (prevLength + 1);
		// Step N copies letters [N, 2N-1] in reverse order, reducing the index quadratically without expanding the string
		final long sourceIndex = 2 * step - 1 - offset;
		if (sourceIndex >= index) {
			throw new IllegalStateException("Seed too short for step " + step);
		}
		return charAt(seed, sourceIndex);
	}

	/**
	 * Finds the smallest step n >= 1 whose cumulative added characters reach addedIndex.
	 */
	private static long findStep(final long addedIndex) {
		// Use BigInteger.sqrt to avoid floating-point precision loss on large indices
		final long approx = BigInteger.valueOf(addedIndex).shiftLeft(1).sqrt().longValue();
		return MathUtils.triangular(approx) >= addedIndex ? approx : approx + 1;
	}

	private static String extractPassword(final Parameters params) {
		return LongStream.range(params.start(), params.start() + params.length())
				.mapToInt(index -> charAt(params.seed(), index))
				.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
				.toString();
	}

	@Override
	public String name() {
		return "Word Pass";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return extractPassword(Parameters.parse(input));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return extractPassword(Parameters.parse(input).withStartOffset(PART2_OFFSET));
	}
}
