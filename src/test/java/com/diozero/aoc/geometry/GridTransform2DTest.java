package com.diozero.aoc.geometry;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

@SuppressWarnings("static-method")
public class GridTransform2DTest {
	@Test
	public void testFromCorrespondencesRotationAndTranslation() {
		final List<Point2D> sources = List.of(new Point2D(0, 0), new Point2D(2, 0), new Point2D(0, 1));
		// Rotate 90 degrees (x, y) -> (-y, x) and translate by (10, 20)
		final List<Point2D> targets = List.of(new Point2D(10, 20), new Point2D(10, 22), new Point2D(9, 20));

		final GridTransform2D transform = GridTransform2D.fromCorrespondences(sources, targets);
		Assertions.assertEquals(new Point2D(8, 21), transform.apply(new Point2D(1, 2)));
	}

	@Test
	public void testFromCorrespondencesReflection() {
		final List<Point2D> sources = List.of(new Point2D(1, 0), new Point2D(0, 2), new Point2D(2, 3));
		// Swap axes (x, y) -> (y, x) and translate by (5, -3)
		final List<Point2D> targets = List.of(new Point2D(5, -2), new Point2D(7, -3), new Point2D(8, -1));

		final GridTransform2D transform = GridTransform2D.fromCorrespondences(sources, targets);
		Assertions.assertEquals(new Point2D(9, 1), transform.apply(new Point2D(4, 4)));
	}
}
