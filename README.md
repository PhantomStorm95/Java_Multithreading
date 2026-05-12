# ParallelDownloadManager

**Author:** Souvik Kar

---

## Resources

1. https://www.geeksforgeeks.org/java/runnable-interface-in-java/
2. https://docs.oracle.com/javase/8/docs/api/java/lang/Thread.html
3. https://solutionsarchitecture.medium.com/java-concurrency-tutorial-from-basics-to-advanced-89f3f6d1a9b9

---

## Overview

This project simulates a concurrent download manager in Java that handles multiple tasks simultaneously. Given a list of files to download, a pool of worker threads processes them in parallel based on the configured `THREAD_POOL_SIZE`.

---

## Q&A

**What was your motivation for building this project?**

I wanted to move beyond basic Java syntax and get hands-on experience with the `java.util.concurrent` package by solving a common real-world problem: handling asynchronous I/O efficiently without blocking the main thread.

---

**What Java multithreading constructs does this project use?**

The project uses `ExecutorService` for thread pool management, `Callable` for returning task results, `Future` for retrieving those results asynchronously, `AtomicInteger` and `AtomicLong` for thread-safe shared counters, and `PriorityBlockingQueue` for priority-based task scheduling.

---

**What is a good real-world analogy for this project?**

Think of a bank with three tellers and a line of customers. Even if one customer takes a long time, the other two tellers keep serving the line. VIP customers (higher-priority tasks) get directed to the front. The bank manager (main thread) waits until all customers are served before locking up and producing an end-of-day report.

---

**Why use `AtomicInteger` instead of a regular `int` with a `synchronized` block?**

Atomic variables use low-level Compare-and-Swap (CAS) CPU instructions to guarantee thread safety without acquiring a lock. A `synchronized` block forces competing threads to wait in line to enter, which adds overhead at scale. For a simple shared counter, `AtomicInteger` achieves the same correctness with significantly less performance cost.

---

**What happens if `THREAD_POOL_SIZE` is much larger than the total number of files?**

The excess threads are created but sit idle, consuming memory without doing any work. This is sometimes called thread bloat. Sizing the pool correctly, typically to the number of available CPU cores for CPU-bound work or larger for I/O-bound work, avoids wasted resources.

---

**Why use `Callable` instead of `Runnable`?**

`Runnable.run()` returns `void` and cannot throw checked exceptions. `Callable<T>` returns a typed result and can propagate checked exceptions to the caller via `Future.get()`. Since each download task needs to report back a status string and handle failure gracefully, `Callable` was the right fit.

---

**How does the project handle a thread that hangs or deadlocks?**

The `awaitTermination()` call acts as a watchdog. If all threads do not finish within the configured timeout, the program falls back to `shutdownNow()`, which sends an interrupt signal to any still-running threads. Each task also checks for `InterruptedException` and re-sets the interrupt flag with `Thread.currentThread().interrupt()` so the signal is not silently swallowed.

---

**Why is calling `shutdown()` necessary?**

Without it, the worker threads in a fixed thread pool are non-daemon threads, meaning they keep the JVM alive indefinitely while waiting for more tasks. Calling `shutdown()` signals the executor to stop accepting new work and lets the currently queued tasks finish, which allows the program to exit cleanly.

---

**How does this compare to what a Java Software Engineer does in industry?**

Production backends use the same `ExecutorService` pattern to process high volumes of API requests, database queries, or data pipeline jobs concurrently. The core ideas here, thread pooling, atomic shared state, structured shutdown, and task result collection via `Future`, appear in frameworks like Spring Boot, Tomcat, and any system that needs to maximize throughput without spawning an unbounded number of threads.

---

**Why is this project relevant for an entry-level Embedded Java Software Engineer role?**

Embedded environments have constrained memory and CPU budgets, so every thread and lock carries real cost. Understanding thread pool sizing, lock-free atomics, and clean shutdown behavior is directly applicable to writing responsive, resource-efficient firmware and control software where wasted overhead or a hung thread can have consequences beyond just slow performance.