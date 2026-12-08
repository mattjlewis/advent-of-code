package com.diozero.aoc.algorithm;

import java.util.Arrays;
import java.util.stream.IntStream;

import com.diozero.aoc.function.TransitionFunction;

public final class BoundedBfs {

	private BoundedBfs() {
	}

	private static final class QueueCursor {
		final int[] queue;
		final int[] depth;
		final boolean[] visited;
		int head = 0;
		int tail = 0;

		QueueCursor(int stateSpaceSize, int maxSteps) {
			this.queue = new int[stateSpaceSize];
			this.depth = new int[stateSpaceSize];
			this.visited = new boolean[stateSpaceSize];
			Arrays.fill(this.depth, -1);
		}

		void enqueueIfUnvisited(int state, int stepDepth) {
			if (state >= 0 && state < queue.length && !visited[state]) {
				visited[state] = true;
				depth[state] = stepDepth;
				queue[tail++] = state;
			}
		}
	}

	public record SearchResult(int[] depth, boolean[] visited) {
		public long sumVisitedIndices() {
			return IntStream.range(0, visited.length).filter(i -> visited[i]).asLongStream().sum();
		}

		public long countVisited() {
			long count = 0L;
			for (boolean seen : visited) {
				if (seen) {
					count++;
				}
			}
			return count;
		}
	}

	public static SearchResult run(int stateSpaceSize, int[] startStates, int maxSteps,
			TransitionFunction transitions) {
		final QueueCursor ctx = new QueueCursor(stateSpaceSize, maxSteps);

		for (int start : startStates) {
			ctx.enqueueIfUnvisited(start, 0);
		}

		while (ctx.head < ctx.tail) {
			final int current = ctx.queue[ctx.head++];
			final int current_depth = ctx.depth[current];
			if (current_depth >= maxSteps) {
				continue;
			}

			transitions.expand(current, next -> ctx.enqueueIfUnvisited(next, current_depth + 1));
		}

		return new SearchResult(ctx.depth, ctx.visited);
	}
}
