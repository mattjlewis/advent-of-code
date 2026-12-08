package com.diozero.aoc.geometry;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Rigid 2D integer grid transformation (dihedral rotation/reflection plus translation).
 */
public record GridTransform2D(int m00, int m01, int m10, int m11, int tx, int ty) {
	// All 8 orthogonal 2D symmetries (dihedral group D4: 4 rotations x 2 reflections)
	private static final int[][] D4_MATRICES = {
			{ 1, 0, 0, 1 }, { -1, 0, 0, 1 }, { 1, 0, 0, -1 }, { -1, 0, 0, -1 },
			{ 0, 1, 1, 0 }, { 0, -1, 1, 0 }, { 0, 1, -1, 0 }, { 0, -1, -1, 0 }
	};

	public Point2D apply(final Point2D point) {
		return new Point2D(m00 * point.x() + m01 * point.y() + tx, m10 * point.x() + m11 * point.y() + ty);
	}

	/**
	 * Finds a rigid grid transformation mapping each source point to its corresponding target point.
	 */
	public static GridTransform2D fromCorrespondences(final List<Point2D> sources, final List<Point2D> targets) {
		if (sources.isEmpty() || sources.size() != targets.size()) {
			throw new IllegalArgumentException("Sources and targets must be non-empty and have equal size");
		}

		final Point2D firstSource = sources.getFirst();
		final Point2D firstTarget = targets.getFirst();

		return Arrays.stream(D4_MATRICES)
				.map(matrix -> anchoredAt(matrix, firstSource, firstTarget))
				.filter(transform -> IntStream.range(0, sources.size())
						.allMatch(i -> transform.apply(sources.get(i)).equals(targets.get(i))))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException(
						"Point correspondences do not define a rigid grid transformation"));
	}

	private static GridTransform2D anchoredAt(final int[] matrix, final Point2D source, final Point2D target) {
		final int mappedX = matrix[0] * source.x() + matrix[1] * source.y();
		final int mappedY = matrix[2] * source.x() + matrix[3] * source.y();
		return new GridTransform2D(matrix[0], matrix[1], matrix[2], matrix[3], target.x() - mappedX,
				target.y() - mappedY);
	}
}
