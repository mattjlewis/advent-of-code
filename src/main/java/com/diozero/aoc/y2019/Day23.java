package com.diozero.aoc.y2019;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.OptionalLong;
import java.util.Queue;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;
import java.util.stream.IntStream;

import org.tinylog.Logger;

import com.diozero.aoc.Day;
import com.diozero.aoc.util.TextParser;
import com.diozero.aoc.y2019.util.IntcodeVirtualMachine;

public class Day23 extends Day {
	private static final int NUM_COMPUTERS = 50;
	private static final int NAT_ADDRESS = 255;

	public static void main(String[] args) {
		new Day23().run();
	}

	@Override
	public String name() {
		return "Category Six";
	}

	@Override
	public String part1(final Path input) throws IOException {
		return Long.toString(runNetwork(input, true));
	}

	@Override
	public String part2(final Path input) throws IOException {
		return Long.toString(runNetwork(input, false));
	}

	private static long runNetwork(final Path input, final boolean haltOnFirstNatPacket) throws IOException {
		final long[] programData = TextParser.loadFirstLineAsCsvLongArray(input);
		final Network network = new Network(haltOnFirstNatPacket, NUM_COMPUTERS, programData);
		return network.run();
	}

	private static final class Network {
		private final boolean haltOnFirstNatPacket;
		private final NAT nat;
		private final Computer[] computers;
		private boolean completed;

		Network(final boolean haltOnFirstNatPacket, final int numComputers, final long[] programData) {
			this.haltOnFirstNatPacket = haltOnFirstNatPacket;
			this.nat = new NAT(this);
			this.computers = IntStream.range(0, numComputers)
					.mapToObj(addr -> new Computer(this, addr, programData))
					.toArray(Computer[]::new);
		}

		long run() {
			// Step all VMs cooperatively on a single thread so idle detection is deterministic and lock-free
			while (!completed) {
				boolean anyActivity = false;
				for (final Computer computer : computers) {
					computer.stepUntilIdle();
					if (completed) {
						break;
					}
					anyActivity |= computer.nic.activity;
				}
				if (!completed && !anyActivity && allIdle()) {
					nat.onNetworkIdle();
				}
			}
			return nat.result();
		}

		void send(final int destAddress, final Packet packet) {
			if (destAddress == NAT_ADDRESS) {
				nat.accept(packet);
				if (haltOnFirstNatPacket) {
					Logger.debug("Got termination packet: {}", packet);
					nat.setResult(packet.y());
					completed = true;
				}
			} else {
				computers[destAddress].nic.enqueue(packet);
			}
		}

		private boolean allIdle() {
			return Arrays.stream(computers).allMatch(computer -> computer.nic.isIdle());
		}

		void complete(final long result) {
			nat.setResult(result);
			completed = true;
		}
	}

	private static final class NAT {
		private final Network network;
		private Packet lastPacket;
		private OptionalLong previousY = OptionalLong.empty();
		private long completionValue;

		NAT(final Network network) {
			this.network = network;
		}

		void accept(final Packet packet) {
			Logger.debug("NAT packet: {}", packet);
			lastPacket = packet;
		}

		void onNetworkIdle() {
			if (lastPacket == null) {
				throw new IllegalStateException("Network stalled without a NAT packet");
			}
			Logger.debug("Network is idle");
			if (previousY.isPresent() && lastPacket.y() == previousY.getAsLong()) {
				Logger.debug("Received a NAT packet with the same y twice in a row: {}", lastPacket);
				network.complete(lastPacket.y());
				return;
			}
			previousY = OptionalLong.of(lastPacket.y());
			network.send(0, lastPacket);
			lastPacket = null;
		}

		void setResult(final long result) {
			this.completionValue = result;
		}

		long result() {
			return completionValue;
		}
	}

	private static final class Computer {
		private final Network network;
		private final NIC nic;
		private final IntcodeVirtualMachine vm;

		Computer(final Network network, final int address, final long[] programData) {
			this.network = network;
			this.nic = new NIC(network, address);
			this.vm = IntcodeVirtualMachine.load(programData, nic, nic);
		}

		void stepUntilIdle() {
			nic.resetTurn();
			while (!nic.yieldedOnEmpty && !network.completed) {
				vm.processInstruction();
			}
		}
	}

	private static final class NIC implements LongSupplier, LongConsumer {
		private final Network network;
		private final int address;
		private final Queue<Packet> rxQueue = new ArrayDeque<>();
		private boolean sentAddress;
		private boolean hasPendingY;
		private long pendingY;
		private int txStage;
		private int txDest;
		private long txX;
		private boolean yieldedOnEmpty;
		private boolean activity;

		NIC(final Network network, final int address) {
			this.network = network;
			this.address = address;
		}

		void resetTurn() {
			yieldedOnEmpty = false;
			activity = false;
		}

		void enqueue(final Packet packet) {
			rxQueue.add(packet);
		}

		boolean isIdle() {
			return rxQueue.isEmpty() && !hasPendingY && txStage == 0 && !activity;
		}

		@Override
		public long getAsLong() {
			if (!sentAddress) {
				sentAddress = true;
				activity = true;
				return address;
			}
			if (hasPendingY) {
				hasPendingY = false;
				activity = true;
				return pendingY;
			}
			final Packet packet = rxQueue.poll();
			if (packet != null) {
				hasPendingY = true;
				pendingY = packet.y();
				activity = true;
				return packet.x();
			}
			// Yield to the next computer once the input queue is empty so no CPU time is wasted spinning
			yieldedOnEmpty = true;
			return -1;
		}

		@Override
		public void accept(final long value) {
			activity = true;
			switch (txStage) {
			case 0 -> {
				txDest = (int) value;
				txStage = 1;
			}
			case 1 -> {
				txX = value;
				txStage = 2;
			}
			default -> {
				txStage = 0;
				network.send(txDest, new Packet(txX, value));
			}
			}
		}
	}

	private record Packet(long x, long y) {
	}
}
