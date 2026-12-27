# Multithreaded Array Sum — Speedup & Efficiency Benchmark

A CS330 (parallel/concurrent computing) project: sum the cubes of every element in a large integer
array, split the work across 1, 2, 4, 6, and 8 Java threads, and measure how much multithreading
actually helps.

## What it does

`ArraySum.main` generates a random `int[]` (values 0–99, fixed seed for reproducibility), computes the
sum of cubes single-threaded as the correctness baseline, then repeats the same computation split into
N contiguous chunks — one `Summer` (`Runnable`) per chunk, each running on its own `Thread`. The main
thread `join()`s all workers and adds up their partial sums. Every parallel result is checked against
the single-thread result and the run fails immediately on a mismatch, so a "fast" run can never also be
a wrong one.

Each thread count is timed with `System.nanoTime()`, averaged over 5 trials, after 2 warmup runs (to
let the JVM JIT-compile before timing starts).

## Results

**Machine:** 13th Gen Intel Core i5-13400F, 10 cores, 32 GB RAM, Windows 11 Pro

| Threads | 10M elements — time (ms) | Speedup | Efficiency | 30M elements — time (ms) | Speedup | Efficiency |
|---|---|---|---|---|---|---|
| 1 | 4.417 | 1.000 | 1.000 | 13.634 | 1.000 | 1.000 |
| 2 | 2.687 | 1.644 | 0.822 | 7.958 | 1.713 | 0.857 |
| 4 | 1.674 | 2.638 | 0.660 | 4.737 | 2.878 | 0.720 |
| 6 | 1.594 | 2.770 | 0.462 | 3.825 | 3.564 | 0.594 |
| 8 | 1.503 | **2.939** | 0.367 | 3.530 | **3.862** | 0.483 |

<p float="left">
  <img src="graphs/speedup.png" width="420" alt="Speedup vs threads for 10M and 30M elements">
  <img src="graphs/efficiency.png" width="420" alt="Efficiency vs threads for 10M and 30M elements">
</p>

Runtime kept dropping all the way to 8 threads for both array sizes — no slowdown was observed in the
required range (1, 2, 4, 6, 8). Best measured time was at 8 threads in both cases: **2.94× speedup** on
10M elements and **3.86× speedup** on 30M elements (both well under the theoretical 8× ceiling, as
expected). The larger array scales better because there's more real work to amortize thread overhead
against.

**Efficiency (speedup ÷ threads) drops steadily as threads increase** — from a perfect 1.0 at a single
thread down to ~0.37–0.48 at 8 threads — because of thread creation/scheduling overhead, contention
between threads, and memory-bandwidth/cache limits on a large sequential array walk. This is the
classic diminishing-returns curve you'd expect from Amdahl's-law-style parallelism, not a sign of a
bug.

## Files

- [`ArraySum.java`](ArraySum.java) — benchmark driver, array generation, single/parallel sum-of-cubes
- [`Summer.java`](Summer.java) — `Runnable` worker that sums one chunk `[min, max)`
- [`results_10M.csv`](results_10M.csv), [`results_30M.csv`](results_30M.csv) — raw benchmark output
- [`RESULTS.txt`](RESULTS.txt) — full results tables plus machine specs
- [`EXPLANATION.txt`](EXPLANATION.txt) — write-up of the approach and why speedup isn't linear
- [`graphs/`](graphs) — execution time, speedup, and efficiency charts

## Running it

```bash
javac ArraySum.java Summer.java
java ArraySum [size] [trials] [seed] [warmupRuns]
# e.g. java ArraySum 30000000 5 0 2
```

## Tech

Java (`Thread`, `Runnable`), no external dependencies

---
Part of the [almuhanna-a.github.io](https://almuhanna-a.github.io) portfolio.
