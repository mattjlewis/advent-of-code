package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.diozero.aoc.Day;

public class Day1 extends Day {
	public static void main(String[] args) {
		new Day1().run();
	}

	@Override
	public String name() {
		return "Dusty Shed";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Integer.toString(Files.lines(input).map(Integer::valueOf)
				.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
				.entrySet().stream()
				.sorted(Map.Entry.<Integer, Long>comparingByValue(Comparator.reverseOrder()))
				.limit(3).mapToInt(Map.Entry::getKey).reduce(1, (a, b) -> a * b));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Integer.toString(Files.lines(input).map(Integer::valueOf)
				.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
				.entrySet().stream().sorted(Map.Entry.<Integer, Long>comparingByValue()).limit(3)
				.mapToInt(Map.Entry::getKey).reduce(1, (a, b) -> a * b));
	}
}
