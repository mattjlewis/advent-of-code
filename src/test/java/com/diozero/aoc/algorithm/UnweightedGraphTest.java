package com.diozero.aoc.algorithm;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.diozero.aoc.algorithm.UnweightedGraph.Distances;

@SuppressWarnings("static-method")
public class UnweightedGraphTest {
	@Test
	public void testDistancesAndStats() {
		final UnweightedGraph<String> graph = UnweightedGraph.<String>builder()
				.addUndirectedEdge("A", "B")
				.addUndirectedEdge("B", "C")
				.addUndirectedEdge("B", "D")
				.build();

		Assertions.assertEquals(4, graph.size());
		Assertions.assertEquals(1, graph.degree("A"));
		Assertions.assertEquals(3, graph.degree("B"));

		final Distances<String> fromA = graph.distancesFrom("A");
		Assertions.assertEquals(0, fromA.distanceTo("A"));
		Assertions.assertEquals(1, fromA.distanceTo("B"));
		Assertions.assertEquals(2, fromA.distanceTo("C"));
		Assertions.assertEquals(2, fromA.distanceTo("D"));

		Assertions.assertEquals(new UnweightedGraph.DistanceStats(2, 5), graph.distanceStats("A"));
		Assertions.assertEquals(new UnweightedGraph.DistanceStats(1, 3), graph.distanceStats("B"));
	}
}
