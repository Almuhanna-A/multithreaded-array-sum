import java.util.Random;

public class ArraySum {
    private static volatile long blackhole;

    static int[] createArray(int size, long seed) {
        Random rand = new Random(seed);
        int[] arr = new int[size];

        for (int i = 0; i < size; i++) {
            // Project requirement: array values must be < 100.
            arr[i] = rand.nextInt(100);
        }

        return arr;
    }

    static long cube(int v) {
        // Use long to avoid overflow when summing many cubes.
        return (long) v * v * v;
    }

    static long sumRange(int[] arr, int startInclusive, int endExclusive) {
        long sum = 0L;
        for (int i = startInclusive; i < endExclusive; i++) {
            sum += cube(arr[i]);
        }
        return sum;
    }

    static long singleSumOfCubes(int[] arr) {
        return sumRange(arr, 0, arr.length);
    }

    static long parallelSumOfCubes(int[] arr, int threadCount) throws InterruptedException {
        if (threadCount <= 0) {
            throw new IllegalArgumentException("threadCount must be positive");
        }

        if (threadCount == 1) {
            return singleSumOfCubes(arr);
        }

        Thread[] threads = new Thread[threadCount];
        Summer[] tasks = new Summer[threadCount];

        int chunk = arr.length / threadCount;
        for (int i = 0; i < threadCount; i++) {
            int start = i * chunk;
            int end = (i == threadCount - 1) ? arr.length : start + chunk;

            tasks[i] = new Summer(arr, start, end);
            threads[i] = new Thread(tasks[i]);
            threads[i].start();
        }

        long total = 0L;
        for (int i = 0; i < threadCount; i++) {
            threads[i].join();
            total += tasks[i].getSum();
        }
        return total;
    }

    public static void main(String[] args) throws Exception {
        int size = 10_000_000; //size of the array to sum; default is 10 million elements
        int trials = 5; //trials to run for each thread count; default is 5
        long seed = 0L; //seed for random number generator; default is 0
        int warmupRuns = 2; // number of warmup runs before timing; default is 2

        if (args.length >= 1) size = Integer.parseInt(args[0]);
        if (args.length >= 2) trials = Integer.parseInt(args[1]);
        if (args.length >= 3) seed = Long.parseLong(args[2]);
        if (args.length >= 4) warmupRuns = Integer.parseInt(args[3]);

        int[] data = createArray(size, seed);

        int[] threadCounts = {1, 2, 4, 6, 8}; //thread counts to test
        double[] avgMs = new double[threadCounts.length];

        long correct = singleSumOfCubes(data);

        for (int i = 0; i < threadCounts.length; i++) {
            int tc = threadCounts[i];

            for (int w = 0; w < warmupRuns; w++) {
                blackhole = parallelSumOfCubes(data, tc);
            }

            long totalNs = 0L;
            for (int t = 0; t < trials; t++) {
                long startNs = System.nanoTime();
                long result = parallelSumOfCubes(data, tc);
                long endNs = System.nanoTime();
                blackhole = result;
                totalNs += (endNs - startNs);

                if (result != correct) {
                    throw new IllegalStateException("Incorrect result for " + tc + " threads");
                }
            }

            avgMs[i] = (double) totalNs / (double) trials / 1_000_000.0;
        }

        double t1 = avgMs[0];

        System.out.println("Sum of cubes benchmark");
        System.out.println("Array size: " + size + ", values: [0, 99], trials: " + trials + ", warmup runs: " + warmupRuns);
        System.out.println("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")");
        System.out.println("Java: " + System.getProperty("java.version") + ", available processors: " + Runtime.getRuntime().availableProcessors());
        String cpu = System.getenv("PROCESSOR_IDENTIFIER");
        if (cpu != null && !cpu.isBlank()) {
            System.out.println("CPU: " + cpu);
        }
        System.out.println();
        System.out.printf("%-8s %-20s %-10s %-15s%n", "Threads", "Execution Time (ms)", "Speedup", "% Improvement");

        double bestMs = Double.POSITIVE_INFINITY;
        int bestIndex = -1;
        for (int i = 0; i < threadCounts.length; i++) {
            int tc = threadCounts[i];
            double tn = avgMs[i];

            double speedup = tn == 0.0 ? Double.POSITIVE_INFINITY : t1 / tn;
            double improvement = t1 == 0.0 ? 0.0 : ((t1 - tn) / t1) * 100.0;

            if (tn < bestMs) {
                bestMs = tn;
                bestIndex = i;
            }

            System.out.printf("%-8d %-20.3f %-10.3f %-15.2f%n", tc, tn, speedup, improvement);
        }

        if (bestIndex >= 0) {
            int bestThreads = threadCounts[bestIndex];
            if (bestIndex == threadCounts.length - 1) {
                System.out.println();
                System.out.println("No performance decrease observed up to " + bestThreads + " threads.");
            } else {
                System.out.println();
                System.out.println("Best measured time is at " + bestThreads + " threads; performance starts to decrease after this thread count.");
            }
        }
    }
}
