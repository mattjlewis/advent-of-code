package com.diozero.aoc.util;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

public record Grid2D<T>(int height, int width, List<T> cells) {
	public Grid2D {
		Objects.requireNonNull(cells);
		if (height < 0 || width < 0 || cells.size() != height * width) {
			throw new IllegalArgumentException("Invalid grid dimensions");
		}
	}

	public boolean inBounds(int y, int x) {
		return y >= 0 && y < height && x >= 0 && x < width;
	}

	public int index(int y, int x) {
		return y * width + x;
	}

	public T at(int y, int x) {
		return atIdx(y * width + x);
	}

	public T atIdx(int idx) {
		return cells.get(idx);
	}

	public IntStream rowIndices() {
		return IntStream.range(0, height);
	}

	public IntStream colIndices() {
		return IntStream.range(0, width);
	}

	public int rowOf(int idx) {
		return idx / width;
	}

	public int colOf(int idx) {
		return idx % width;
	}

	public int manhatten(int idx1, int idx2) {
		return Math.abs(rowOf(idx1) - rowOf(idx2)) + Math.abs(colOf(idx1) - colOf(idx2));
	}

	public static <T> T iterateToFixpoint(T initial, UnaryOperator<T> step) {
		T current = initial;
		while (true) {
			T next = step.apply(current);
			if (next.equals(current)) {
				return current;
			}
			current = next;
		}
	}
}
