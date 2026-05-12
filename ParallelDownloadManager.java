import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * ParallelDownloadManager — Advanced Java Multithreading Demo
 *
 * Real-world simulation of a concurrent file download manager.
 * Demonstrates thread pooling, atomic counters, graceful shutdown,
 * priority queuing, retry logic, and per-thread progress tracking.
 *
 * Core concepts illustrated:
 *   - ExecutorService with a fixed thread pool
 *   - AtomicInteger / AtomicLong for thread-safe shared state
 *   - PriorityBlockingQueue for weighted task scheduling
 *   - Callable + Future for result retrieval
 *   - Structured exception handling inside threads
 *   - Graceful shutdown pattern (shutdown → awaitTermination → shutdownNow)
 */
public class ParallelDownloadManager {

    // ---------- configuration ----------
    private static final int   THREAD_POOL_SIZE  = 3;
    private static final int   MAX_RETRIES       = 2;
    private static final long  SIMULATED_DELAY_MS = 1200;
    private static final double FAILURE_RATE      = 0.20; // 20% random failure chance

    // ---------- shared, thread-safe counters ----------
    private static final AtomicInteger successCount  = new AtomicInteger(0);
    private static final AtomicInteger failureCount  = new AtomicInteger(0);
    private static final AtomicInteger retryCount    = new AtomicInteger(0);
    private static final AtomicLong    totalBytes    = new AtomicLong(0);

    // ------------------------------------------------------------------ //
    //  DownloadTask — the unit of work submitted to the thread pool        //
    // ------------------------------------------------------------------ //
    static class DownloadTask implements Callable<String>, Comparable<DownloadTask> {

        private final String fileName;
        private final long   fileSizeBytes;
        private final int    priority;         // lower number = higher priority
        private final Random rng = new Random();

        DownloadTask(String fileName, long fileSizeBytes, int priority) {
            this.fileName      = fileName;
            this.fileSizeBytes = fileSizeBytes;
            this.priority      = priority;
        }

        @Override
        public int compareTo(DownloadTask other) {
            return Integer.compare(this.priority, other.priority);
        }

        /**
         * call() executes on whichever worker thread picks up this task.
         * Returns a status string that the main thread can read via Future.get().
         */
        @Override
        public String call() {
            String thread = Thread.currentThread().getName();
            int attempt = 0;

            while (attempt <= MAX_RETRIES) {
                attempt++;
                try {
                    if (attempt > 1) {
                        retryCount.incrementAndGet();
                        System.out.printf("  [RETRY %d/%d] %-20s  (%s)%n",
                                attempt - 1, MAX_RETRIES, fileName, thread);
                    } else {
                        System.out.printf("  [START]       %-20s  (%s)%n", fileName, thread);
                    }

                    // Simulate network I/O — in a real downloader this would be
                    // an HTTP request; sleep represents blocking on the socket.
                    Thread.sleep(SIMULATED_DELAY_MS + rng.nextInt(400));

                    // Simulate random network failures
                    if (rng.nextDouble() < FAILURE_RATE) {
                        throw new RuntimeException("Simulated network timeout");
                    }

                    // Success path
                    successCount.incrementAndGet();
                    totalBytes.addAndGet(fileSizeBytes);
                    System.out.printf("  [DONE]  ✓    %-20s  %s  (%s)%n",
                            fileName, formatBytes(fileSizeBytes), thread);
                    return "SUCCESS:" + fileName;

                } catch (InterruptedException e) {
                    // The thread pool is shutting down — stop immediately.
                    Thread.currentThread().interrupt();
                    System.err.printf("  [INTERRUPTED] %s%n", fileName);
                    return "INTERRUPTED:" + fileName;

                } catch (RuntimeException e) {
                    if (attempt > MAX_RETRIES) {
                        failureCount.incrementAndGet();
                        System.err.printf("  [FAILED] ✗    %-20s  after %d attempt(s)%n",
                                fileName, attempt);
                        return "FAILED:" + fileName;
                    }
                    // else loop again for retry
                }
            }
            return "UNKNOWN:" + fileName;
        }
    }

    // ------------------------------------------------------------------ //
    //  main                                                                //
    // ------------------------------------------------------------------ //
    public static void main(String[] args) throws InterruptedException {

        // Priority queue: tasks with lower priority number run first.
        // PriorityBlockingQueue is thread-safe — multiple threads can
        // poll from it simultaneously without a synchronized block.
        PriorityBlockingQueue<DownloadTask> taskQueue = new PriorityBlockingQueue<>();

        taskQueue.add(new DownloadTask("SystemUpdate.zip",   524_288_000L, 1)); // high priority
        taskQueue.add(new DownloadTask("Report_Q4.pdf",        2_097_152L, 2));
        taskQueue.add(new DownloadTask("ProfilePhoto.png",       204_800L, 3));
        taskQueue.add(new DownloadTask("TrainingVideo.mp4",  1_073_741_824L, 2));
        taskQueue.add(new DownloadTask("AppConfig.json",          10_240L, 1)); // also high priority
        taskQueue.add(new DownloadTask("DataDump.csv",        314_572_800L, 3));
        taskQueue.add(new DownloadTask("Thumbnail.jpg",           51_200L, 3));

        int totalTasks = taskQueue.size();

        // Create a fixed thread pool — exactly THREAD_POOL_SIZE worker threads
        // are created upfront and reused across all tasks (no overhead of
        // spawning a new thread per task, which would be costly at scale).
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        // Collect Future handles so we can inspect each result later
        List<Future<String>> futures = new ArrayList<>();

        System.out.println("=".repeat(60));
        System.out.printf(" ParallelDownloadManager  |  %d worker thread(s)%n", THREAD_POOL_SIZE);
        System.out.println("=".repeat(60));
        System.out.println();

        long wallStart = System.currentTimeMillis();

        // Drain the priority queue and submit every task to the pool.
        // executor.submit() is non-blocking — it queues the Callable and
        // returns a Future immediately; the actual work runs concurrently.
        while (!taskQueue.isEmpty()) {
            DownloadTask task = taskQueue.poll();
            futures.add(executor.submit(task));
        }

        // ---------- graceful shutdown sequence ----------
        // 1. shutdown()      — no new tasks accepted; existing tasks finish
        // 2. awaitTermination — block until all tasks complete or timeout fires
        // 3. shutdownNow()   — fallback: interrupt running threads
        executor.shutdown();
        boolean cleanExit = executor.awaitTermination(120, TimeUnit.SECONDS);
        if (!cleanExit) {
            System.err.println("[WARN] Timeout reached — forcing shutdown.");
            executor.shutdownNow();
        }

        long wallEnd = System.currentTimeMillis();

        // ---------- results ----------
        System.out.println();
        System.out.println("=".repeat(60));
        System.out.println(" DOWNLOAD SUMMARY");
        System.out.println("=".repeat(60));

        // Future.get() retrieves the return value from Callable.call().
        // By the time we reach here all threads have finished, so get()
        // returns immediately (no blocking).
        for (Future<String> f : futures) {
            try {
                System.out.println("  " + f.get());
            } catch (ExecutionException e) {
                System.err.println("  Task threw unexpected exception: " + e.getCause());
            }
        }

        System.out.println();
        System.out.printf("  Tasks submitted : %d%n", totalTasks);
        System.out.printf("  Successful      : %d%n", successCount.get());
        System.out.printf("  Failed          : %d%n", failureCount.get());
        System.out.printf("  Retries issued  : %d%n", retryCount.get());
        System.out.printf("  Data transferred: %s%n", formatBytes(totalBytes.get()));
        System.out.printf("  Wall-clock time : %.2f s%n", (wallEnd - wallStart) / 1000.0);
        System.out.println();
        System.out.println("All worker threads closed. Exiting.");
    }

    // Utility: human-readable byte sizes
    private static String formatBytes(long bytes) {
        if (bytes >= 1_073_741_824) return String.format("%.2f GB", bytes / 1_073_741_824.0);
        if (bytes >= 1_048_576)     return String.format("%.2f MB", bytes / 1_048_576.0);
        if (bytes >= 1_024)         return String.format("%.2f KB", bytes / 1_024.0);
        return bytes + " B";
    }
}