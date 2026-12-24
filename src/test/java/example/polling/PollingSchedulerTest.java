package org.example.polling;

import org.example.config.PollingProperties;
import org.example.service.AlreadyRunningException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тесты планировщика без Thread.sleep: используются Awaitility и CountDownLatch. */
class PollingSchedulerTest {

    private ScheduledThreadPoolExecutor pool;
    private PollingScheduler scheduler;

    private void create(int threads) {
        PollingProperties props = new PollingProperties();
        props.setThreads(threads);
        props.setIntervalSeconds(1);
        pool = new ScheduledThreadPoolExecutor(threads);
        scheduler = new PollingScheduler(pool, props);
    }

    @AfterEach
    void cleanUp() {
        scheduler.shutdown();
    }

    @Test
    void taskIsRepeated() {
        create(1);
        AtomicInteger calls = new AtomicInteger();

        scheduler.start(List.of(new PollTask("a", "1")), task -> calls.incrementAndGet());

        await().atMost(Duration.ofSeconds(5)).until(() -> calls.get() >= 2);
        assertTrue(scheduler.isRunning());
        assertEquals(List.of(new PollTask("a", "1")), scheduler.getTasks());
    }

    @Test
    void stopPreventsFurtherRuns() {
        create(1);
        AtomicInteger calls = new AtomicInteger();
        scheduler.start(List.of(new PollTask("a", "1")), task -> calls.incrementAndGet());
        await().atMost(Duration.ofSeconds(5)).until(() -> calls.get() >= 1);

        scheduler.stop();
        int afterStop = calls.get();

        assertFalse(scheduler.isRunning());
        assertTrue(scheduler.getTasks().isEmpty());
        await().during(Duration.ofMillis(1500)).atMost(Duration.ofSeconds(4))
                .until(() -> calls.get() == afterStop);
    }

    @Test
    void neverMoreThanNTasksAtOnce() throws Exception {
        create(2);
        AtomicInteger running = new AtomicInteger();
        AtomicInteger maxRunning = new AtomicInteger();
        CountDownLatch twoStarted = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        List<PollTask> tasks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            tasks.add(new PollTask("a", "q" + i));
        }
        scheduler.start(tasks, task -> {
            maxRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
            twoStarted.countDown();
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
        });

        assertTrue(twoStarted.await(5, TimeUnit.SECONDS));
        // даём шанс запуститься лишним задачам и проверяем, что их нет
        await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(3))
                .until(() -> running.get() == 2);
        release.countDown();

        assertEquals(2, maxRunning.get());
    }

    @Test
    void startTwiceThrowsButWorksAfterStop() {
        create(1);
        scheduler.start(List.of(new PollTask("a", "1")), task -> { });

        assertThrows(AlreadyRunningException.class,
                () -> scheduler.start(List.of(new PollTask("a", "2")), task -> { }));

        scheduler.stop();
        scheduler.start(List.of(new PollTask("a", "2")), task -> { });
        assertTrue(scheduler.isRunning());
    }

    @Test
    void exceptionInTaskDoesNotStopSchedule() {
        create(1);
        AtomicInteger calls = new AtomicInteger();

        scheduler.start(List.of(new PollTask("a", "1")), task -> {
            calls.incrementAndGet();
            throw new IllegalStateException("fail");
        });

        await().atMost(Duration.ofSeconds(5)).until(() -> calls.get() >= 2);
    }

    @Test
    void shutdownTerminatesPool() {
        create(1);
        scheduler.start(List.of(new PollTask("a", "1")), task -> { });

        scheduler.shutdown();

        assertTrue(pool.isShutdown());
        assertFalse(scheduler.isRunning());
    }
}
