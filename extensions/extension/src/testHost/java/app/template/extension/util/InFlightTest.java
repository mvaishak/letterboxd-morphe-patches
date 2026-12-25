package app.template.extension.util;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class InFlightTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        InFlight<String, Integer> shared = new InFlight<>();
        Queue<Runnable> queue = new ConcurrentLinkedQueue<>();
        AtomicInteger work = new AtomicInteger(), delivered = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> callers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Thread thread = new Thread(() -> {
                try { start.await(); } catch (InterruptedException e) { throw new AssertionError(e); }
                shared.submit("same-film", queue::add, Runnable::run, () -> work.incrementAndGet(),
                        (value, error) -> { check(error == null && value == 1, "same result"); delivered.incrementAndGet(); });
            });
            callers.add(thread); thread.start();
        }
        start.countDown();
        for (Thread thread : callers) thread.join();
        check(queue.size() == 1, "20 overlapping requests produce one task");
        queue.remove().run();
        check(work.get() == 1 && delivered.get() == 20, "every waiter receives completion");
        shared.submit("same-film", queue::add, Runnable::run, () -> 2,
                (value, error) -> check(value == 2, "completion is not a stale cache"));
        queue.remove().run();
        shared.submit("failure", queue::add, Runnable::run, () -> { throw new Exception("offline"); },
                (value, error) -> check(value == null && "offline".equals(error.getMessage()), "error delivered"));
        queue.remove().run();
        shared.submit("failure", queue::add, Runnable::run, () -> 3,
                (value, error) -> check(value == 3 && error == null, "failed key can retry"));
        queue.remove().run();
        shared.submit("reject", task -> { throw new RejectedExecutionException(); }, Runnable::run, () -> 0,
                (value, error) -> check(error instanceof RejectedExecutionException, "rejection delivered"));
        shared.submit("reject", queue::add, Runnable::run, () -> 4, (value, error) -> check(value == 4, "rejected key can retry"));
        queue.remove().run();
        shared.submit("callback", queue::add, Runnable::run, () -> 5,
                (value, error) -> { throw new IllegalStateException("subscriber"); });
        shared.submit("callback", queue::add, Runnable::run, () -> 0,
                (value, error) -> check(value == 5, "bad subscriber does not starve another"));
        try { queue.remove().run(); throw new AssertionError("callback error swallowed"); }
        catch (IllegalStateException expected) { }
        Queue<Runnable> firstDelivery = new ArrayDeque<>(), secondDelivery = new ArrayDeque<>();
        shared.submit("mixed", queue::add, firstDelivery::add, () -> 9,
                (value, error) -> check(value == 9, "first delivery executor"));
        shared.submit("mixed", queue::add, secondDelivery::add, () -> 0,
                (value, error) -> check(value == 9, "second delivery executor"));
        queue.remove().run();
        check(firstDelivery.size() == 1 && secondDelivery.size() == 1, "each subscriber keeps its own delivery executor");
        firstDelivery.remove().run(); secondDelivery.remove().run();
        ExecutorService delivery = Executors.newSingleThreadExecutor(r -> new Thread(r, "delivery"));
        try {
            CountDownLatch done = new CountDownLatch(1);
            shared.submit("thread", queue::add, delivery, () -> 6, (value, error) -> {
                check(Thread.currentThread().getName().equals("delivery"), "callback thread preserved"); done.countDown();
            });
            queue.remove().run();
            check(done.await(3, TimeUnit.SECONDS), "asynchronous callback completes");
        } finally { delivery.shutdownNow(); }
        System.out.println("In-flight concurrency/error/retry/thread checks passed");
    }
}
