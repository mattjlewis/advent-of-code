package com.diozero.aoc.geometry;

public record Point4D(int x, int y, int z, int w) {

	public Point4D delta(Point4D other) {
		return new Point4D(other.x - x, other.y - y, other.z - z, other.w - w);
	}

	public boolean isAdjacentTo(Point4D other) {
		return !equals(other) && Math.abs(other.x - x) <= 1 && Math.abs(other.y - y) <= 1
				&& Math.abs(other.z - z) <= 1 && Math.abs(other.w - w) <= 1;
	}
}
