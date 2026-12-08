package com.diozero.aoc.function;

import java.util.function.IntConsumer;

@FunctionalInterface
public interface TransitionFunction {
	void expand(int state, IntConsumer nextStateSink);
}
