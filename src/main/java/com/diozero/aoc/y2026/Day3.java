package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.diozero.aoc.Day;
import com.diozero.aoc.geometry.Point2D;
import com.diozero.aoc.util.ArrayUtil;
import com.diozero.aoc.util.TextParser;

public class Day3 extends Day {
	public static void main(String[] args) {
		new Day3().run();
	}

	@Override
	public String name() {
		return "Foggy Forest";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final Set<Point2D> trees = TextParser.loadPoints(input);

		// Each grid-aligned square is counted once, from its top edge.
		return Long.toString(ArrayUtil.pairCombinations(List.copyOf(trees))
				.filter(edge -> isGridAlignedSquare(trees, edge.first(), edge.second())).count());
	}

	@Override
	public String part2(final Path input) throws IOException {
		final Set<Point2D> trees = TextParser.loadPoints(input);

		// Every square has four edges. Exactly one 90-degree rotation of each edge
		// lands on the other two corners.
		return Long.toString(ArrayUtil.pairCombinations(List.copyOf(trees))
				.mapToLong(edge -> squaresFromEdge(trees, edge.first(), edge.second())).sum() / 4);
	}

	private static boolean isGridAlignedSquare(final Set<Point2D> trees, final Point2D a,
			final Point2D b) {
		final Point2D delta = a.delta(b);
		if (delta.y() != 0 || delta.x() == 0) {
			return false;
		}

		final int side = Math.abs(delta.x());
		final Point2D left = delta.x() > 0 ? a : b;
		final Point2D right = delta.x() > 0 ? b : a;
		final Point2D down = new Point2D(0, side);
		return trees.contains(left.translate(down)) && trees.contains(right.translate(down));
	}

	private static long squaresFromEdge(final Set<Point2D> trees, final Point2D a,
			final Point2D b) {
		final Point2D delta = a.delta(b);
		return Stream.of(delta.rotateTurns(Point2D.Axis.X, 1), delta.rotateTurns(Point2D.Axis.X, 3))
				.filter(rotation -> trees.contains(a.translate(rotation))
						&& trees.contains(b.translate(rotation)))
				.count();
	}
}
