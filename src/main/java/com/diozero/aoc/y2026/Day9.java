package com.diozero.aoc.y2026;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.Grid2D;

public class Day9 extends Day {
	public enum Dir {
		UP(-1, 0, 1), DOWN(1, 0, 2), LEFT(0, -1, 4), RIGHT(0, 1, 8);

		public final int dRow;
		public final int dCol;
		public final int mask;

		Dir(int dRow, int dCol, int mask) {
			this.dRow = dRow;
			this.dCol = dCol;
			this.mask = mask;
		}

		public Dir opposite() {
			return switch (this) {
			case UP -> DOWN;
			case DOWN -> UP;
			case LEFT -> RIGHT;
			case RIGHT -> LEFT;
			};
		}
	}

	public enum Tile {
		OBSTRUCTION('#', 0, 0), DAMAGED('.', 0, 0), VERTICAL('|', Dir.UP.mask | Dir.DOWN.mask, 2),
		HORIZONTAL('-', Dir.LEFT.mask | Dir.RIGHT.mask, 3), TRACE_F('F', Dir.DOWN.mask | Dir.RIGHT.mask, 5),
		TRACE_7('7', Dir.DOWN.mask | Dir.LEFT.mask, 7), TRACE_L('L', Dir.UP.mask | Dir.RIGHT.mask, 11),
		TRACE_J('J', Dir.UP.mask | Dir.LEFT.mask, 13);

		public final char symbol;
		public final int connMask;
		public final long baseCost;

		Tile(char symbol, int connMask, long baseCost) {
			this.symbol = symbol;
			this.connMask = connMask;
			this.baseCost = baseCost;
		}

		public static Tile fromChar(char ch) {
			return Arrays.stream(values()).filter(t -> t.symbol == ch).findFirst()
					.orElseThrow(() -> new IllegalArgumentException("Unknown tile: " + ch));
		}

		public static Optional<Tile> fromConnMask(int mask) {
			if (Integer.bitCount(mask) != 2) {
				return Optional.empty();
			}
			return Arrays.stream(values()).filter(t -> t.connMask == mask).findFirst();
		}

		public boolean connects(Dir dir) {
			return this != OBSTRUCTION && this != DAMAGED && (connMask & dir.mask) != 0;
		}

		public boolean isTrace() {
			return baseCost > 0;
		}
	}

	private static Grid2D<Tile> parseGrid(Path input) throws IOException {
		List<String> lines = Files.lines(input).map(String::trim).filter(s -> !s.isEmpty()).toList();

		int rows = lines.size();
		int cols = lines.getFirst().length();
		List<Tile> cells = lines.stream().flatMap(line -> line.chars().mapToObj(c -> Tile.fromChar((char) c))).toList();

		return new Grid2D<>(rows, cols, cells);
	}

	private static Grid2D<Tile> propagateImmediate(Grid2D<Tile> grid) {
		final List<Tile> next_cells = grid.rowIndices().boxed()
				.flatMap(r -> grid.colIndices().mapToObj(c -> deduceCell(grid, r.intValue(), c))).toList();
		return new Grid2D<>(grid.height(), grid.width(), next_cells);
	}

	private static Tile deduceCell(Grid2D<Tile> grid, int r, int c) {
		Tile current = grid.at(r, c);
		if (current != Tile.DAMAGED) {
			return current;
		}

		int forcedMask = 0;
		int possibleMask = 0;

		for (Dir dir : Dir.values()) {
			int nr = r + dir.dRow;
			int nc = c + dir.dCol;
			if (!grid.inBounds(nr, nc)) {
				continue;
			}
			Tile neighbor = grid.at(nr, nc);
			if (neighbor == Tile.OBSTRUCTION) {
				continue;
			}
			if (neighbor == Tile.DAMAGED) {
				possibleMask |= dir.mask;
			} else if (neighbor.connects(dir.opposite())) {
				forcedMask |= dir.mask;
				possibleMask |= dir.mask;
			}
		}

		// Every trace connects in exactly 2 directions:
		// - If 2 directions are forced, those 2 form the trace.
		// - If only 2 directions are possible in total, both must be used.
		if (Integer.bitCount(forcedMask) == 2) {
			return Tile.fromConnMask(forcedMask).orElse(Tile.DAMAGED);
		}
		if (Integer.bitCount(possibleMask) == 2) {
			return Tile.fromConnMask(possibleMask).orElse(Tile.DAMAGED);
		}

		return Tile.DAMAGED;
	}

	private static long totalPrintCost(Grid2D<Tile> grid) {
		return grid.rowIndices().mapToLong(r -> grid.colIndices().mapToLong(c -> {
			Tile t = grid.at(r, c);
			if (!t.isTrace()) {
				return 0L;
			}
			long weight = 1L + r + 1000L * c;
			return t.baseCost * weight;
		}).sum()).sum();
	}

	public static void main(String[] args) {
		new Day9().run();
	}

	@Override
	public String name() {
		return "Peaceful Parlor";
	}

	@Override
	public String part1(final Path input) throws IOException {
		final Grid2D<Tile> initial = parseGrid(input);

		Grid2D<Tile> deduced = Grid2D.iterateToFixpoint(initial, Day9::propagateImmediate);

		return Long.toString(totalPrintCost(deduced));
	}

	@Override
	public String part2(final Path input) throws IOException {
		final Grid2D<Tile> initial = parseGrid(input);

		final int height = initial.height();
		final int width = initial.width();
		final Tile[] board = initial.cells().toArray(Tile[]::new);

		int traceCount = (int) Arrays.stream(board).filter(t -> t != Tile.OBSTRUCTION).count();
		if (traceCount == 0) {
			return "";
		}

		int[] connMasks = new int[board.length];
		for (int i = 0; i < board.length; i++) {
			if (board[i] != Tile.OBSTRUCTION && board[i] != Tile.DAMAGED) {
				connMasks[i] = board[i].connMask;
			}
		}

		Tile[] solved = searchSingleLoop(board, connMasks, height, width, traceCount);
		if (solved == null) {
			throw new IllegalStateException("No single closed loop found for board");
		}

		return Long.toString(totalPrintCost(new Grid2D<>(height, width, List.of(solved))));
	}

	private static Tile[] searchSingleLoop(Tile[] baseBoard, int[] baseMasks, int rows, int cols,
			int targetTraceTiles) {
		Tile[] board = baseBoard.clone();
		int[] masks = baseMasks.clone();

		if (!propagateWithLoopCheck(board, masks, rows, cols, targetTraceTiles)) {
			return null;
		}

		// Minimum Remaining Values (MRV): branch on the unresolved tile with fewest valid masks
		int bestIdx = -1;
		List<Integer> bestCandidates = null;

		for (int idx = 0; idx < board.length; idx++) {
			if (board[idx] == Tile.DAMAGED) {
				List<Integer> candidates = candidateMasks(board, masks, rows, cols, idx);
				if (candidates.isEmpty()) {
					return null;
				}
				if (bestCandidates == null || candidates.size() < bestCandidates.size()) {
					bestIdx = idx;
					bestCandidates = candidates;
					if (bestCandidates.size() == 2) {
						// Still worth checking 1 first; 2 is small, keep scanning for any 1-candidate tile
					}
				}
			}
		}

		if (bestCandidates == null || bestIdx == -1) {
			return isSingleClosedCycle(board, masks, rows, cols, targetTraceTiles) ? board : null;
		}

		for (int candMask : bestCandidates) {
			Tile[] nextBoard = board.clone();
			int[] nextMasks = masks.clone();

			if (wouldClosePrematureLoop(nextBoard, nextMasks, rows, cols, bestIdx, candMask, targetTraceTiles)) {
				continue;
			}

			nextMasks[bestIdx] = candMask;
			nextBoard[bestIdx] = Tile.fromConnMask(candMask).orElseThrow();

			Tile[] result = searchSingleLoop(nextBoard, nextMasks, rows, cols, targetTraceTiles);
			if (result != null) {
				return result;
			}
		}

		return null;
	}

	private static boolean propagateWithLoopCheck(Tile[] board, int[] masks, int rows, int cols, int targetTraceTiles) {
		boolean changed;
		do {
			changed = false;

			// 1. Validate all already-placed trace tiles have valid connections and enough open capacity
			for (int idx = 0; idx < board.length; idx++) {
				Tile t = board[idx];
				if (t == Tile.OBSTRUCTION || t == Tile.DAMAGED) {
					continue;
				}
				int r = idx / cols;
				int c = idx % cols;
				int matched = 0;
				int openDamaged = 0;

				for (Dir dir : Dir.values()) {
					boolean hasEdge = (masks[idx] & dir.mask) != 0;
					int nr = r + dir.dRow;
					int nc = c + dir.dCol;
					boolean inBounds = nr >= 0 && nr < rows && nc >= 0 && nc < cols;

					if (hasEdge) {
						if (!inBounds) {
							return false;
						}
						int nIdx = nr * cols + nc;
						Tile nTile = board[nIdx];
						if (nTile == Tile.OBSTRUCTION) {
							return false;
						}
						if (nTile == Tile.DAMAGED) {
							openDamaged++;
						} else if ((masks[nIdx] & dir.opposite().mask) != 0) {
							matched++;
						} else {
							// Placed neighbor explicitly does NOT connect back
							return false;
						}
					}
				}

				if (matched + openDamaged < 2) {
					return false;
				}
			}

			// 2. Deduce forced damaged tiles
			for (int idx = 0; idx < board.length; idx++) {
				if (board[idx] != Tile.DAMAGED) {
					continue;
				}
				List<Integer> cands = candidateMasks(board, masks, rows, cols, idx);
				if (cands.isEmpty()) {
					return false;
				}
				if (cands.size() == 1) {
					int chosen = cands.getFirst().intValue();
					if (wouldClosePrematureLoop(board, masks, rows, cols, idx, chosen, targetTraceTiles)) {
						return false;
					}
					masks[idx] = chosen;
					board[idx] = Tile.fromConnMask(chosen).orElseThrow();
					changed = true;
				}
			}
		} while (changed);

		return true;
	}

	private static List<Integer> candidateMasks(Tile[] board, int[] masks, int rows, int cols, int idx) {
		int r = idx / cols;
		int c = idx % cols;
		int required = 0;
		int forbidden = 0;

		for (Dir dir : Dir.values()) {
			int nr = r + dir.dRow;
			int nc = c + dir.dCol;
			if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
				forbidden |= dir.mask;
				continue;
			}

			int nIdx = nr * cols + nc;
			Tile nTile = board[nIdx];
			if (nTile == Tile.OBSTRUCTION) {
				forbidden |= dir.mask;
			} else if (nTile != Tile.DAMAGED) {
				if ((masks[nIdx] & dir.opposite().mask) != 0) {
					required |= dir.mask;
				} else {
					forbidden |= dir.mask;
				}
			}
		}

		if (Integer.bitCount(required) > 2 || (required & forbidden) != 0) {
			return List.of();
		}

		final int reqMask = required;
		final int okMask = ~forbidden;

		return Arrays.stream(Tile.values()).filter(Tile::isTrace).mapToInt(t -> t.connMask)
				.filter(m -> (m & reqMask) == reqMask && (m & okMask) == m).boxed().toList();
	}

	private static boolean wouldClosePrematureLoop(Tile[] board, int[] masks, int rows, int cols, int idx, int candMask,
			int targetTraceTiles) {
		int r = idx / cols;
		int c = idx % cols;

		// Every direction in candMask must lead to a valid non-obstruction cell that doesn't reject us
		for (Dir dir : Dir.values()) {
			if ((candMask & dir.mask) == 0) {
				continue;
			}
			int nr = r + dir.dRow;
			int nc = c + dir.dCol;
			if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
				return true;
			}
			int nIdx = nr * cols + nc;
			Tile nTile = board[nIdx];
			if (nTile == Tile.OBSTRUCTION) {
				return true;
			}
			if (nTile != Tile.DAMAGED && (masks[nIdx] & dir.opposite().mask) == 0) {
				return true;
			}
		}

		// Temporarily apply candMask and check if idx starts a closed cycle with < targetTraceTiles
		int prevMask = masks[idx];
		Tile prevTile = board[idx];
		masks[idx] = candMask;
		board[idx] = Tile.fromConnMask(candMask).orElseThrow();

		boolean premature = closesSmallCycleFrom(board, masks, rows, cols, idx, targetTraceTiles);

		masks[idx] = prevMask;
		board[idx] = prevTile;
		return premature;
	}

	private static boolean closesSmallCycleFrom(Tile[] board, int[] masks, int rows, int cols, int startIdx,
			int targetTraceTiles) {
		// Follow confirmed bidirectional edges from startIdx
		for (Dir startDir : Dir.values()) {
			if ((masks[startIdx] & startDir.mask) == 0) {
				continue;
			}
			int nr = startIdx / cols + startDir.dRow;
			int nc = startIdx % cols + startDir.dCol;
			if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
				continue;
			}
			int curr = nr * cols + nc;
			if (board[curr] == Tile.DAMAGED || (masks[curr] & startDir.opposite().mask) == 0) {
				continue;
			}

			int prev = startIdx;
			int steps = 1;

			while (curr != startIdx && steps <= targetTraceTiles) {
				int cr = curr / cols;
				int cc = curr % cols;
				int next = -1;

				for (Dir dir : Dir.values()) {
					if ((masks[curr] & dir.mask) == 0) {
						continue;
					}
					int tr = cr + dir.dRow;
					int tc = cc + dir.dCol;
					if (tr < 0 || tr >= rows || tc < 0 || tc >= cols) {
						continue;
					}
					int tIdx = tr * cols + tc;
					if (tIdx == prev) {
						continue;
					}
					if (board[tIdx] == Tile.DAMAGED) {
						// Open end; cannot be a closed loop yet along this branch
						next = -2;
						break;
					}
					if ((masks[tIdx] & dir.opposite().mask) != 0) {
						next = tIdx;
						break;
					}
				}

				if (next < 0) {
					break;
				}
				prev = curr;
				curr = next;
				steps++;
			}

			if (curr == startIdx && steps < targetTraceTiles) {
				return true;
			}
		}

		return false;
	}

	private static boolean isSingleClosedCycle(Tile[] board, int[] masks, int rows, int cols, int targetTraceTiles) {
		int start = -1;
		for (int i = 0; i < board.length; i++) {
			if (board[i] != Tile.OBSTRUCTION) {
				if (board[i] == Tile.DAMAGED || Integer.bitCount(masks[i]) != 2) {
					return false;
				}
				if (start == -1) {
					start = i;
				}
			}
		}
		if (start == -1) {
			return true;
		}

		int visited = 0;
		int prev = -1;
		int curr = start;
		do {
			visited++;
			int cr = curr / cols;
			int cc = curr % cols;
			int next = -1;

			for (Dir dir : Dir.values()) {
				if ((masks[curr] & dir.mask) == 0) {
					continue;
				}
				int nr = cr + dir.dRow;
				int nc = cc + dir.dCol;
				if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
					return false;
				}
				int nIdx = nr * cols + nc;
				if ((masks[nIdx] & dir.opposite().mask) != 0 && nIdx != prev) {
					next = nIdx;
					break;
				}
			}
			if (next == -1) {
				return false;
			}
			prev = curr;
			curr = next;
		} while (curr != start && visited <= targetTraceTiles);

		return curr == start && visited == targetTraceTiles;
	}
}
