package concurrency;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class BlockingQueue<T> {
    private final Queue<T> queue;
    private final int capacity;

    private final ReentrantLock lock;
    private final Condition notFull;
    private final Condition notEmpty;

    public BlockingQueue(int capacity) {
        this(capacity, false);
    }

    public BlockingQueue(int capacity, boolean fair) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be > 0");
        }
        this.capacity = capacity;
        this.queue = new ArrayDeque<>(capacity);
        this.lock = new ReentrantLock(fair);
        this.notFull = lock.newCondition();
        this.notEmpty = lock.newCondition();
    }

    // Blocks if the queue is full until space becomes available
    public void put(T item) throws InterruptedException {
        if (item == null) {
            throw new NullPointerException("Null elements are not permitted");
        }
        lock.lockInterruptibly();
        try {
            while (queue.size() == capacity) {
                notFull.await();
            }
            queue.add(item);
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    // Blocks if the queue is empty until an element becomes available
    public T take() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (queue.isEmpty()) {
                notEmpty.await();
            }
            T item = queue.remove();
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }

    // Non-blocking insert: returns false immediately if full
    public boolean offer(T item) {
        if (item == null) {
            throw new NullPointerException("Null elements are not permitted");
        }
        lock.lock();
        try {
            if (queue.size() == capacity) {
                return false;
            }
            queue.add(item);
            notEmpty.signal();
            return true;
        } finally {
            lock.unlock();
        }
    }

    // Non-blocking removal: returns null immediately if empty
    public T poll() {
        lock.lock();
        try {
            if (queue.isEmpty()) {
                return null;
            }
            T item = queue.remove();
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();
        try {
            return queue.size();
        } finally {
            lock.unlock();
        }
    }

    // --- Driver Demo ---
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> blockingQueue = new BlockingQueue<>(2, true);

        AtomicInteger threadId = new AtomicInteger(1);
        ExecutorService executor = new ThreadPoolExecutor(
                4, 4,
                0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(10),
                r -> new Thread(r, "Worker-" + threadId.getAndIncrement())
        );

        // 2 Fast Producers
        for (int p = 1; p <= 2; p++) {
            final int producerId = p;
            executor.submit(() -> {
                String name = Thread.currentThread().getName();
                try {
                    for (int k = 1; k <= 3; k++) {
                        String msg = "P" + producerId + "-Task" + k;
                        blockingQueue.put(msg);
                        System.out.println(name + " put -> " + msg);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        // 2 Slower Consumers
        for (int c = 1; c <= 2; c++) {
            executor.submit(() -> {
                String name = Thread.currentThread().getName();
                try {
                    for (int k = 1; k <= 3; k++) {
                        Thread.sleep(300);
                        String msg = blockingQueue.take();
                        System.out.println(name + " took <- " + msg);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        executor.shutdown();
        if (!executor.awaitTermination(15, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }
        System.out.println("Done. Remaining size = " + blockingQueue.size());
    }
}