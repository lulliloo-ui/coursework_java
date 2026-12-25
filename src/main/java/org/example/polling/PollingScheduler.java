package org.example.polling;

import jakarta.annotation.PreDestroy;
import org.example.config.PollingProperties;
import org.example.service.AlreadyRunningException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Component
public class PollingScheduler {

    private static final Logger log = LoggerFactory.getLogger(PollingScheduler.class);

    private final ScheduledExecutorService pool;
    private final PollingProperties props;
    private final List<ScheduledFuture<?>> futures = new ArrayList<>();
    private List<PollTask> tasks = List.of();
    private boolean running;

    public PollingScheduler(ScheduledExecutorService pool, PollingProperties props) {
        this.pool = pool;
        this.props = props;
    }

    public synchronized void start(List<PollTask> newTasks, Consumer<PollTask> action) {
        if (running) {
            throw new AlreadyRunningException("Опрос уже запущен");
        }
        for (PollTask task : newTasks) {
            futures.add(pool.scheduleWithFixedDelay(
                    () -> runSafely(action, task), 0, props.getIntervalSeconds(), TimeUnit.SECONDS));
        }
        tasks = List.copyOf(newTasks);
        running = true;
    }

    public synchronized void stop() {
        for (ScheduledFuture<?> future : futures) {
            future.cancel(false);
        }
        futures.clear();
        tasks = List.of();
        running = false;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    public synchronized List<PollTask> getTasks() {
        return tasks;
    }

    @PreDestroy
    public void shutdown() {
        stop();
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private void runSafely(Consumer<PollTask> action, PollTask task) {
        try {
            action.accept(task);
        } catch (RuntimeException e) {
            log.error("Необработанная ошибка задачи {}: {}", task, e.getMessage());
        }
    }
}
