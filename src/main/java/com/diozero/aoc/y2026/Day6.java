package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.diozero.aoc.Day;
import com.diozero.aoc.algorithm.UnweightedGraph;
import com.diozero.aoc.algorithm.UnweightedGraph.Distances;
import com.diozero.aoc.geometry.GridTransform2D;
import com.diozero.aoc.geometry.Point2D;

public class Day6 extends Day {
	private static final Pattern CONNECTION_PATTERN = Pattern.compile("(\\d+)-(.+)");
	private static final Pattern COMMA_PATTERN = Pattern.compile(",");

	public static void main(String[] args) {
		new Day6().run();
	}

	@Override
	public String name() {
		return "Obscured Airfield";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final UnweightedGraph<Integer> graph = loadGraph(input);
		// The most central node minimizes maximum hop distance (eccentricity), breaking ties by total distance
		return graph.nodes().stream().min(Comparator.comparing(graph::distanceStats)).orElseThrow().toString();
	}

	@Override
	public String part2(final Path input) throws IOException {
		final UnweightedGraph<Integer> graph = loadGraph(input);
		final Map<Integer, Point2D> grid = reconstructGrid(graph);

		final Point2D sourceTarget = grid.get(Integer.valueOf(isSample() ? 7 : 2026));
		if (sourceTarget == null) {
			return NOT_APPLICABLE;
		}

		final List<Point2D> anchors = List.of(grid.get(Integer.valueOf(1)), grid.get(Integer.valueOf(2)),
				grid.get(Integer.valueOf(3)));
		final List<Point2D> targets = isSample()
				? List.of(new Point2D(11, 20), new Point2D(10, 22), new Point2D(12, 20))
				: List.of(new Point2D(47, 30), new Point2D(29, 59), new Point2D(56, 35));

		final GridTransform2D transform = GridTransform2D.fromCorrespondences(anchors, targets);
		return transform.apply(sourceTarget).toString(false);
	}

	private static UnweightedGraph<Integer> loadGraph(final Path input) throws IOException {
		final UnweightedGraph.Builder<Integer> builder = UnweightedGraph.builder();
		try (Stream<String> lines = Files.lines(input)) {
			lines.map(CONNECTION_PATTERN::matcher).filter(Matcher::matches)
					.forEach(matcher -> addConnections(builder, matcher));
		}
		return builder.build();
	}

	private static void addConnections(final UnweightedGraph.Builder<Integer> builder, final Matcher matcher) {
		final Integer light = Integer.valueOf(matcher.group(1));
		COMMA_PATTERN.splitAsStream(matcher.group(2)).map(String::trim).map(Integer::valueOf)
				.forEach(neighbour -> builder.addUndirectedEdge(light, neighbour));
	}

	/**
	 * Embeds the unweighted grid graph into [0, side) x [0, side) using only 3 BFS passes and O(1) math per node.
	 */
	private static Map<Integer, Point2D> reconstructGrid(final UnweightedGraph<Integer> graph) {
		final int side = (int) Math.sqrt(graph.size());
		if (side * side != graph.size()) {
			throw new IllegalArgumentException("The wire graph is not a square grid");
		}

		final List<Integer> corners = graph.nodes().stream().filter(node -> graph.degree(node) == 2).toList();
		if (corners.size() != 4) {
			throw new IllegalArgumentException("Expected four corner lights");
		}

		final Integer origin = corners.getFirst();
		final List<Integer> originNeighbours = graph.neighbours(origin);
		final Integer xAxisNeighbour = originNeighbours.getFirst();

		final Distances<Integer> fromOrigin = graph.distancesFrom(origin);
		final Distances<Integer> fromXNeighbour = graph.distancesFrom(xAxisNeighbour);

		// Distinguish the (side - 1, 0) corner from (0, side - 1) by its shorter distance to xAxisNeighbour
		final Integer xCorner = corners.stream().filter(corner -> !corner.equals(origin)).filter(
				corner -> fromOrigin.distanceTo(corner) == side - 1 && fromXNeighbour.distanceTo(corner) == side - 2)
				.findFirst().orElseThrow(() -> new IllegalArgumentException("Could not locate adjacent corner light"));

		final Distances<Integer> fromXCorner = graph.distancesFrom(xCorner);

		return graph.nodes().stream().collect(Collectors.toMap(node -> node,
				node -> solveGridCoordinate(side, fromOrigin.distanceTo(node), fromXCorner.distanceTo(node))));
	}

	private static Point2D solveGridCoordinate(final int side, final int distOrigin, final int distXCorner) {
		// Since distOrigin = x + y and distXCorner = (side - 1 - x) + y, their difference yields 2*x directly
		final int doubledX = distOrigin - distXCorner + (side - 1);
		if ((doubledX & 1) != 0) {
			throw new IllegalArgumentException("Malformed grid distances");
		}
		final int x = doubledX / 2;
		final int y = distOrigin - x;
		if (x < 0 || x >= side || y < 0 || y >= side) {
			throw new IllegalArgumentException("Computed coordinate out of grid bounds: (" + x + "," + y + ")");
		}
		return new Point2D(x, y);
	}
}
