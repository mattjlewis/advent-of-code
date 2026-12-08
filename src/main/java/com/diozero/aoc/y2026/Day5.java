package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import com.diozero.aoc.Day;
import com.diozero.aoc.algorithm.BoundedBfs;

public class Day5 extends Day {
	private static final int MAX_VALUE = 9999;
	private static final int STATE_SPACE = MAX_VALUE + 1;

	private interface Button {
		public static Button parse(String token) {
			if (!token.startsWith("[") || !token.endsWith("]")) {
				throw new IllegalArgumentException("Malformed button token: " + token);
			}
			final String body = token.substring(1, token.length() - 1);

			return switch (body) {
			case "oct" -> new Octal();
			case "bksp" -> new Backspace();
			default -> {
				final int arrow = body.indexOf("->");
				if (arrow >= 0) {
					final int from = Integer.parseInt(body.substring(0, arrow));
					final int to = Integer.parseInt(body.substring(arrow + 2));
					yield new ReplaceDigit(from, to);
				}
				final char prefix = body.charAt(0);
				yield switch (prefix) {
				case '*' -> new Multiply(Integer.parseInt(body.substring(1)));
				case '/' -> new Divide(Integer.parseInt(body.substring(1)));
				default -> new Append(Integer.parseInt(body));
				};
			}
			};
		}

		public int apply(int value);
	}

	private record Append(int append) implements Button {
		@Override
		public int apply(int value) {
			if (value == 0) {
				return append;
			}
			int scale = 1;
			int temp = append;
			do {
				scale *= 10;
				temp /= 10;
			} while (temp > 0);
			return value * scale + append;
		}
	}

	private record Multiply(int factor) implements Button {
		@Override
		public int apply(int value) {
			return value * factor;
		}
	}

	private record Divide(int divisor) implements Button {
		@Override
		public int apply(int value) {
			return value / divisor;
		}
	}

	private record ReplaceDigit(int fromDigit, int toDigit) implements Button {
		private static int replaceDigit(int value, int fromDigit, int toDigit) {
			if (value == 0) {
				return fromDigit == 0 ? toDigit : 0;
			}
			int result = 0;
			int place = 1;
			int rem = value;
			while (rem > 0) {
				int digit = rem % 10;
				int mapped = (digit == fromDigit) ? toDigit : digit;
				result += mapped * place;
				place *= 10;
				rem /= 10;
			}
			return result;
		}

		@Override
		public int apply(int value) {
			return replaceDigit(value, fromDigit, toDigit);
		}
	}

	private record Octal() implements Button {
		private static int toOctalAsDecimal(int value) {
			if (value == 0) {
				return 0;
			}
			int result = 0;
			int place = 1;
			int rem = value;
			while (rem > 0) {
				int octDigit = rem & 7;
				result += octDigit * place;
				place *= 10;
				rem >>>= 3;
			}
			return result;
		}

		@Override
		public int apply(int value) {
			return toOctalAsDecimal(value);
		}
	}

	private record Backspace() implements Button {
		@Override
		public int apply(int value) {
			return value / 10;
		}
	}

	private static long sumReachable(List<Button> buttons, int maxPresses) {
		BoundedBfs.SearchResult result = BoundedBfs.run(STATE_SPACE, new int[] { 0 }, maxPresses,
				(current, sink) -> buttons.forEach(button -> sink.accept(button.apply(current))));
		return result.sumVisitedIndices();
	}

	public static void main(String[] args) {
		new Day5().run();
	}

	@Override
	public String name() {
		return "Rhythmic Factory";
	}

	private static List<Button> parseButtons(final Path input) throws IOException {
		return Arrays.stream(Files.lines(input).findFirst().orElseThrow().split("\\s+"))
				.map(Button::parse).toList();
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Long.toString(sumReachable(parseButtons(input), 3));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Long.toString(sumReachable(parseButtons(input), MAX_VALUE));
	}
}
