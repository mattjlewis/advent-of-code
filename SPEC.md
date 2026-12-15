# SPEC.md Project Specification

Advent of Code Solver

## Goals

1. The code is readable and logical, includes meaningful comments, and is easy to comprehend
1. The solution is efficient in terms of execution time and memory allocation - avoid brute force
1. No external dependencies other than a logging framework (tinylog) and mathematics library (Hipparchus)
1. Use latest Java features
1. Adopt a functional programming approach, including use of Java Streams, over traditional sequential / iterative solutions
1. Make use of regular expressions where they simplify parsing
1. Extract common utilities into separate packages as follows:
    1. Algorithms such as Dijkstra and A*: `com.diozero.aoc.algorithm`
    1. Functional programming utilities: `com.diozero.aoc.function`
    1. Geometry: `com.diozero.aoc.geometry`
    1. Text parsing and general utilities: `com.diozero.aoc.util`
1. Refactor as much reusable code as possible into the above packages so that the solution implementation is clear, simple and elegant

## Standards

1. Adopt [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html), except use lower camel case for local variables
1. Mark variables and function parameters as final where possible
1. Always do explicit boxing / unboxing
