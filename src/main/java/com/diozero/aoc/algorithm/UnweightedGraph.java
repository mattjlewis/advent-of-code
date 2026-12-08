package com.diozero.aoc.algorithm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compact unweighted graph backed by dense integer indices for fast primitive-array traversals.
 */
public final class UnweightedGraph<K> {
	private final List<K> nodes;
	private final Map<K, Integer> indexByNode;
	private final int[][] adjacency;

	private UnweightedGraph(final List<K> nodes, final Map<K, Integer> indexByNode, final int[][] adjacency) {
		this.nodes = nodes;
		this.indexByNode = indexByNode;
		this.adjacency = adjacency;
	}

	/**
	 * Summary of shortest-path distances from a single source node.
	 */
	public record DistanceStats(int eccentricity, int sum) implements Comparable<DistanceStats> {
		private static final Comparator<DistanceStats> COMPARATOR = Comparator.comparingInt(DistanceStats::eccentricity)
				.thenComparingInt(DistanceStats::sum);

		@Override
		public int compareTo(final DistanceStats other) {
			return COMPARATOR.compare(this, other);
		}
	}

	/**
	 * Shortest-path distances from a source node indexed by node ID.
	 */
	public record Distances<K>(Map<K, Integer> indexByNode, int[] distances) {
		public int distanceTo(final K target) {
			final Integer index = indexByNode.get(target);
			if (index == null) {
				throw new IllegalArgumentException("Unknown node: " + target);
			}
			return distances[index];
		}

		public DistanceStats stats() {
			final IntSummaryStatistics summary = Arrays.stream(distances).filter(d -> d >= 0).summaryStatistics();
			if (summary.getCount() == 0) {
				return new DistanceStats(0, 0);
			}
			return new DistanceStats(summary.getMax(), (int) summary.getSum());
		}
	}

	public static <K> Builder<K> builder() {
		return new Builder<>();
	}

	public int size() {
		return nodes.size();
	}

	public List<K> nodes() {
		return nodes;
	}

	public int degree(final K node) {
		return adjacency[indexOf(node)].length;
	}

	public List<K> neighbours(final K node) {
		return Arrays.stream(adjacency[indexOf(node)]).mapToObj(nodes::get).toList();
	}

	/**
	 * Computes unweighted shortest-path distances from start to all reachable nodes via primitive BFS.
	 */
	public Distances<K> distancesFrom(final K start) {
		final int startIndex = indexOf(start);
		final int numNodes = nodes.size();
		final BoundedBfs.SearchResult result = BoundedBfs.run(numNodes, new int[] { startIndex }, numNodes,
				(current, sink) -> {
					for (final int neighbour : adjacency[current]) {
						sink.accept(neighbour);
					}
				});
		return new Distances<>(indexByNode, result.depth());
	}

	public DistanceStats distanceStats(final K start) {
		return distancesFrom(start).stats();
	}

	private int indexOf(final K node) {
		final Integer index = indexByNode.get(node);
		if (index == null) {
			throw new IllegalArgumentException("Unknown node: " + node);
		}
		return index;
	}

	public static final class Builder<K> {
		private final Map<K, Set<K>> edges = new LinkedHashMap<>();

		public Builder<K> addDirectedEdge(final K from, final K to) {
			edges.computeIfAbsent(from, _ -> new LinkedHashSet<>()).add(to);
			edges.computeIfAbsent(to, _ -> new LinkedHashSet<>());
			return this;
		}

		public Builder<K> addUndirectedEdge(final K first, final K second) {
			addDirectedEdge(first, second);
			addDirectedEdge(second, first);
			return this;
		}

		public UnweightedGraph<K> build() {
			final List<K> nodes = new ArrayList<>(edges.keySet());
			final Map<K, Integer> indexByNode = new HashMap<>(nodes.size() * 2);
			for (int i = 0; i < nodes.size(); i++) {
				indexByNode.put(nodes.get(i), i);
			}

			// Pre-pack adjacency lists into primitive int arrays to avoid boxing during BFS
			final int[][] adjacency = new int[nodes.size()][];
			for (int i = 0; i < nodes.size(); i++) {
				adjacency[i] = edges.get(nodes.get(i)).stream().mapToInt(indexByNode::get).toArray();
			}
			return new UnweightedGraph<>(List.copyOf(nodes), Map.copyOf(indexByNode), adjacency);
		}
	}
}
