package com.diozero.aoc.y2020;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;

import com.diozero.aoc.Day;

public class Day15 extends Day {
	private static final Pattern COMMA_PATTERN = Pattern.compile(",");

	public static void main(String[] args) {
		new Day15().run();
	}

	@Override
	public String name() {
		return "Rambunctious Recitation";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Integer.toString(computeNth(parseStartingNumbers(input), 2020));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Integer.toString(computeNth(parseStartingNumbers(input), 30_000_000));
	}

	private static int[] parseStartingNumbers(final Path input) throws IOException {
		return COMMA_PATTERN.splitAsStream(Files.readString(input).trim())
				.mapToInt(Integer::parseInt)
				.toArray();
	}

	private static int computeNth(final int[] startingNumbers, final int iterations) {
		final int maxStarting = Arrays.stream(startingNumbers).max().orElse(0);
		// Every generated value before turn N is strictly less than N, so a flat array avoids 30M HashMap lookups and Integer boxing
		final int[] lastSpoken = new int[Math.max(iterations, maxStarting + 1)];
		for (int i = 0; i < startingNumbers.length - 1; i++) {
			lastSpoken[startingNumbers[i]] = i + 1;
		}

		int current = startingNumbers[startingNumbers.length - 1];
		for (int turn = startingNumbers.length; turn < iterations; turn++) {
			final int prevTurn = lastSpoken[current];
			lastSpoken[current] = turn;
			current = prevTurn == 0 ? 0 : turn - prevTurn;
		}

		return current;
	}
}
