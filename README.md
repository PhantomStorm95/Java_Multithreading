Author
Souvik Kar

Resources
1. https://www.geeksforgeeks.org/java/runnable-interface-in-java/
2. https://docs.oracle.com/javase/8/docs/api/java/lang/Thread.html
3. https://solutionsarchitecture.medium.com/java-concurrency-tutorial-from-basics-to-advanced-89f3f6d1a9b9

Overview
This project is simulating a concurrent download manager in Java where we can handle multiple tasks at once.
In a nutshell, we have some list of files to download and a bunch of worker threads handle it based on THREAD_POOL_SIZE.

What was your motivation for building this Java project?
I wanted to move beyond basic syntax and master the java.util.concurrent package by solving a common real-world problem: handling asynchronous I/O efficiently.

What are the Java multi-threading specfic code used here?
I leveraged ExecutorService for pool management, Callable for task results, and PriorityBlockingQueue to handle task orchestration.

What is a good real-world analogy for this project if you had to explain in laymans terms?
Think of a bank with three tellers (threads) and a line of customers; even if one customer is slow, the other tellers keep the line moving, and VIPs (priority) get to skip to the front.

Why did you use AtomicInteger instead of a regular int with a syncronized block?
Atomic variables use low-level 'Compare-and-Swap' operations, which provide thread safety without the heavy performance overhead of locking the entire JVM.

What happens if the THEAD_POOL_SIZE is much larger than the total number of files?
The system will spawn unnecessary threads that sit idle in memory, creating 'thread leakage' and wasting system resources.

Why did you use Callable instead of Runnable?
I needed the download tasks to return a status string and handle checked exceptions, both of which Callable supports while Runnable does not.

How does your project handle if 1 thread is in deadlock?
The awaitTermination watchdog acts as a fail-safe, forcing a shutdownNow() to interrupt any hanging threads if they exceed the time limit.

Why do you need to call the shutdown() method?
It tells the executor to stop accepting new tasks while allowing the current ones to finish, preventing the program from hanging indefinitely or exiting mid-download.

How does this project compare to work a Java Software Engineer will do in industry?
This mimics how enterprise backends process massive data batches or API requests concurrently to maximize server throughput and minimize user wait times.

Why would this project be releavnt for a position at CNH for a entry level Embedded Java Software Engineer?
In embedded systems, resources are tight, so mastering thread pooling and atomic operations is essential for building responsive, crash-proof firmware.