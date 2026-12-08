package com.diozero.aoc.y2025;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import com.diozero.aoc.Day;
import com.diozero.aoc.geometry.CompassDirection;
import com.diozero.aoc.geometry.Point2D;
import com.diozero.aoc.util.TextParser;

public class Day4 extends Day {
	public static void main(String[] args) {
		new Day4().run();
	}

	@Override
	public String name() {
		return "Printing Department";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final PrintRoom print_room = new PrintRoom(TextParser.loadPoints(input, '@'));

		return Long.toString(print_room.paperCoords.stream().filter(print_room::isAccessible).count());
	}

	@Override
	public String part2(final Path input) throws IOException {
		final PrintRoom print_room = new PrintRoom(TextParser.loadPoints(input, '@'));
		final int start_count = print_room.paperCoords.size();

		while (true) {
			final Set<Point2D> accessible_rolls_of_paper = print_room.paperCoords.stream()
					.filter(print_room::isAccessible).collect(Collectors.toSet());
			if (accessible_rolls_of_paper.isEmpty()) {
				break;
			}
			print_room.paperCoords.removeAll(accessible_rolls_of_paper);
		}

		return Integer.toString(start_count - print_room.paperCoords.size());
	}

	private static record PrintRoom(Set<Point2D> paperCoords) {
		public boolean isAccessible(Point2D p) {
			/*
			 * The forklifts can only access a roll of paper if there are fewer than four rolls of
			 * paper in the eight adjacent positions.
			 */
			return paperCoords.contains(p)
					&& CompassDirection.stream().map(p::move).filter(paperCoords::contains).count() < 4;
		}
	}
}
