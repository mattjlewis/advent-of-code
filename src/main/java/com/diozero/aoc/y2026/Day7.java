package com.diozero.aoc.y2026;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.diozero.aoc.Day;
import com.diozero.aoc.geometry.Point2D;

public class Day7 extends Day {
	public static void main(String[] args) {
		new Day7().run();
	}

	private sealed interface Constraint permits Fixed, Offset, Between {
		Stream<String> variables();

		void populateRow(Map<String, Integer> indices, Rational[] row, int rhsXCol, int rhsYCol);

		static Constraint parse(String line) {
			return Fixed.parse(line)
					.orElseGet(() -> Offset.parse(line).orElseGet(() -> Between.parse(line).orElseThrow(
							() -> new IllegalArgumentException("Unrecognized constraint: " + line))));
		}
	}

	private record Fixed(String name, Point2D pos) implements Constraint {
		// E.g. A is at 10606,13707
		private static final Pattern PATTERN = Pattern.compile("(\\w+) is at (\\d+),(\\d+)");

		public static Optional<Constraint> parse(String line) {
			final Matcher matcher = PATTERN.matcher(line);
			if (!matcher.matches()) {
				return Optional.empty();
			}
			return Optional.of(new Fixed(matcher.group(1),
					new Point2D(Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)))));
		}

		@Override
		public Stream<String> variables() {
			return Stream.of(name);
		}

		@Override
		public void populateRow(Map<String, Integer> indices, Rational[] row, int rhsXCol, int rhsYCol) {
			final int idx = indices.get(name);
			row[idx] = row[idx].add(Rational.ONE);
			row[rhsXCol] = Rational.of(pos.x());
			row[rhsYCol] = Rational.of(pos.y());
		}
	}

	private record Offset(String name, String base, Point2D delta) implements Constraint {
		// E.g. B is +17,-161 from A
		private static final Pattern PATTERN = Pattern.compile("(\\w+) is ([+-]\\d+),([+-]\\d+) from (\\w+)");

		public static Optional<Constraint> parse(String line) {
			final Matcher matcher = PATTERN.matcher(line);
			if (!matcher.matches()) {
				return Optional.empty();
			}
			return Optional.of(new Offset(matcher.group(1), matcher.group(4),
					new Point2D(Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)))));
		}

		@Override
		public Stream<String> variables() {
			return Stream.of(name, base);
		}

		@Override
		public void populateRow(Map<String, Integer> indices, Rational[] row, int rhsXCol, int rhsYCol) {
			final int name_idx = indices.get(name);
			final int base_idx = indices.get(base);
			row[name_idx] = row[name_idx].add(Rational.ONE);
			row[base_idx] = row[base_idx].subtract(Rational.ONE);
			row[rhsXCol] = Rational.of(delta.x());
			row[rhsYCol] = Rational.of(delta.y());
		}
	}

	private record Between(String name, String left, String right) implements Constraint {
		// E.g. SHOVEL is between F and C
		private static final Pattern PATTERN = Pattern.compile("(\\w+) is between (\\w+) and (\\w+)");

		public static Optional<Constraint> parse(String line) {
			final Matcher matcher = PATTERN.matcher(line);
			if (!matcher.matches()) {
				return Optional.empty();
			}
			return Optional.of(new Between(matcher.group(1), matcher.group(2), matcher.group(3)));
		}

		@Override
		public Stream<String> variables() {
			return Stream.of(name, left, right);
		}

		@Override
		public void populateRow(Map<String, Integer> indices, Rational[] row, int rhsXCol, int rhsYCol) {
			final int name_idx = indices.get(name);
			final int left_idx = indices.get(left);
			final int right_idx = indices.get(right);
			// Multiply by 2 to keep exact integer coefficients: 2*M - L - R = 0
			row[name_idx] = row[name_idx].add(Rational.TWO);
			row[left_idx] = row[left_idx].subtract(Rational.ONE);
			row[right_idx] = row[right_idx].subtract(Rational.ONE);
		}
	}

	private record Rational(BigInteger num, BigInteger den) {
		static final Rational ZERO = new Rational(BigInteger.ZERO, BigInteger.ONE);
		static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);
		static final Rational TWO = new Rational(BigInteger.TWO, BigInteger.ONE);

		static Rational of(long value) {
			return value == 0 ? ZERO : new Rational(BigInteger.valueOf(value), BigInteger.ONE);
		}

		static Rational of(BigInteger num, BigInteger den) {
			if (den.signum() == 0) {
				throw new ArithmeticException("Division by zero");
			}
			if (num.signum() == 0) {
				return ZERO;
			}
			if (den.signum() < 0) {
				num = num.negate();
				den = den.negate();
			}
			final BigInteger gcd = num.gcd(den);
			return new Rational(num.divide(gcd), den.divide(gcd));
		}

		boolean isZero() {
			return num.signum() == 0;
		}

		boolean isOne() {
			return num.equals(BigInteger.ONE) && den.equals(BigInteger.ONE);
		}

		Rational add(Rational other) {
			if (isZero()) {
				return other;
			}
			if (other.isZero()) {
				return this;
			}
			return of(num.multiply(other.den).add(other.num.multiply(den)), den.multiply(other.den));
		}

		Rational subtract(Rational other) {
			if (other.isZero()) {
				return this;
			}
			return of(num.multiply(other.den).subtract(other.num.multiply(den)), den.multiply(other.den));
		}

		Rational multiply(Rational other) {
			if (isZero() || other.isZero()) {
				return ZERO;
			}
			return of(num.multiply(other.num), den.multiply(other.den));
		}

		Rational divide(Rational other) {
			if (other.isZero()) {
				throw new ArithmeticException("Cannot divide by zero");
			}
			if (isZero()) {
				return ZERO;
			}
			return of(num.multiply(other.den), den.multiply(other.num));
		}

		int intValueExact() {
			final BigInteger[] qr = num.divideAndRemainder(den);
			if (qr[1].signum() != 0) {
				throw new ArithmeticException("Non-integer coordinate: " + num + "/" + den);
			}
			return qr[0].intValueExact();
		}
	}

	private static List<Constraint> loadConstraints(final Path input) throws IOException {
		try (Stream<String> lines = Files.lines(input)) {
			return lines.map(String::trim).filter(line -> !line.isEmpty()).map(Constraint::parse).toList();
		}
	}

	private static Optional<Point2D> solveFor(List<Constraint> constraints, String target) {
		final Map<String, Integer> indices = buildVariableIndices(constraints);
		final Integer target_col = indices.get(target);
		if (target_col == null) {
			return Optional.empty();
		}

		final int num_vars = indices.size();
		// Solve X and Y in a single augmented matrix since they share identical variable coefficients
		final Rational[][] matrix = buildAugmentedMatrix(constraints, indices, num_vars);
		final int pivot_rows = reduceToRowEchelon(matrix, num_vars);
		verifyConsistent(matrix, pivot_rows, num_vars);

		return Optional.of(extractPoint(matrix, pivot_rows, num_vars, target_col, target));
	}

	private static Map<String, Integer> buildVariableIndices(List<Constraint> constraints) {
		final Map<String, Integer> indices = new HashMap<>();
		constraints.stream().flatMap(Constraint::variables)
				.forEach(name -> indices.computeIfAbsent(name, _ -> indices.size()));
		return indices;
	}

	private static Rational[][] buildAugmentedMatrix(List<Constraint> constraints, Map<String, Integer> indices,
			int numVars) {
		final int num_rows = constraints.size();
		final int total_cols = numVars + 2;
		final Rational[][] matrix = new Rational[num_rows][total_cols];

		for (int r = 0; r < num_rows; r++) {
			Arrays.fill(matrix[r], Rational.ZERO);
			constraints.get(r).populateRow(indices, matrix[r], numVars, numVars + 1);
		}
		return matrix;
	}

	private static int reduceToRowEchelon(Rational[][] matrix, int numVars) {
		final int num_rows = matrix.length;
		final int total_cols = numVars + 2;
		int pivot_row = 0;

		for (int col = 0; col < numVars && pivot_row < num_rows; col++) {
			final int selected_row = findPivotRow(matrix, pivot_row, col);
			if (selected_row == -1) {
				continue;
			}
			swapRows(matrix, pivot_row, selected_row);
			normalizeRow(matrix[pivot_row], col, total_cols);
			eliminateColumn(matrix, pivot_row, col, total_cols);
			pivot_row++;
		}
		return pivot_row;
	}

	private static int findPivotRow(Rational[][] matrix, int startRow, int col) {
		for (int r = startRow; r < matrix.length; r++) {
			if (!matrix[r][col].isZero()) {
				return r;
			}
		}
		return -1;
	}

	private static void swapRows(Rational[][] matrix, int rowA, int rowB) {
		if (rowA != rowB) {
			final Rational[] temp = matrix[rowA];
			matrix[rowA] = matrix[rowB];
			matrix[rowB] = temp;
		}
	}

	private static void normalizeRow(Rational[] row, int pivotCol, int totalCols) {
		final Rational pivot_val = row[pivotCol];
		if (pivot_val.isOne()) {
			return;
		}
		for (int c = pivotCol; c < totalCols; c++) {
			if (!row[c].isZero()) {
				row[c] = row[c].divide(pivot_val);
			}
		}
	}

	private static void eliminateColumn(Rational[][] matrix, int pivotRow, int pivotCol, int totalCols) {
		final Rational[] pivot = matrix[pivotRow];
		for (int r = 0; r < matrix.length; r++) {
			if (r == pivotRow || matrix[r][pivotCol].isZero()) {
				continue;
			}
			final Rational factor = matrix[r][pivotCol];
			for (int c = pivotCol; c < totalCols; c++) {
				if (!pivot[c].isZero()) {
					matrix[r][c] = matrix[r][c].subtract(factor.multiply(pivot[c]));
				}
			}
		}
	}

	private static void verifyConsistent(Rational[][] matrix, int pivotRows, int numVars) {
		for (int r = pivotRows; r < matrix.length; r++) {
			if (!matrix[r][numVars].isZero() || !matrix[r][numVars + 1].isZero()) {
				throw new IllegalStateException("Inconsistent system of constraints at row " + r);
			}
		}
	}

	private static Point2D extractPoint(Rational[][] rref, int pivotRows, int numVars, int targetCol, String target) {
		for (int r = 0; r < pivotRows; r++) {
			if (rref[r][targetCol].isOne() && isSingleVariableRow(rref[r], numVars, targetCol)) {
				return new Point2D(rref[r][numVars].intValueExact(), rref[r][numVars + 1].intValueExact());
			}
		}
		throw new IllegalStateException("Target location is underdetermined: " + target);
	}

	private static boolean isSingleVariableRow(Rational[] row, int numVars, int targetCol) {
		for (int c = 0; c < numVars; c++) {
			if (c != targetCol && !row[c].isZero()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public String name() {
		return "Lava Flows";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final List<Constraint> constraints = loadConstraints(input);
		return solveFor(constraints, "SHOVEL").orElseThrow().toString(false);
	}

	@Override
	public String part2(final Path input) throws IOException {
		final List<Constraint> constraints = loadConstraints(input);
		// The sample dataset only includes SHOVEL and does not define location X
		return solveFor(constraints, "X").map(p -> p.toString(false)).orElse(NOT_APPLICABLE);
	}
}
