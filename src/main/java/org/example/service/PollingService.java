package org.example.service;

import org.example.config.PollingProperties;
import org.example.dto.StartRequest;
import org.example.dto.StatusResponse;
import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import org.example.polling.PollSettings;
import org.example.polling.PollTask;
import org.example.polling.PollTaskRunner;
import org.example.polling.PollingScheduler;
import org.example.storage.SynchronizedStorage;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PollingService {

    private final PollingProperties props;
    private final Aggregator aggregator;
    private final PollingScheduler scheduler;
    private final PollTaskRunner runner;
    private final SynchronizedStorage storage;
    private volatile DataFormat activeFormat;

    public PollingService(PollingProperties props, Aggregator aggregator, PollingScheduler scheduler,
                          PollTaskRunner runner, SynchronizedStorage storage) {
        this.props = props;
        this.aggregator = aggregator;
        this.scheduler = scheduler;
        this.runner = runner;
        this.storage = storage;
        this.activeFormat = parseFormat(props.getFormat());
    }

    public synchronized StatusResponse start(StartRequest request) {
        if (scheduler.isRunning()) {
            throw new AlreadyRunningException("Опрос уже запущен");
        }
        StartRequest req = request == null ? new StartRequest(null, null, null) : request;

        DataFormat format = parseFormat(req.format());
        boolean append = parseAppend(req.mode());
        List<PollTask> tasks = buildTasks(req.sources());
        String path = filePath(format);

        if (!append) {
            storage.reset(path);
        }
        PollSettings settings = new PollSettings(format, path, props.getLimit());
        scheduler.start(tasks, task -> runner.run(task, settings));
        activeFormat = format;
        return status();
    }

    public synchronized StatusResponse stop() {
        scheduler.stop();
        return status();
    }

    public StatusResponse status() {
        return new StatusResponse(scheduler.isRunning(), props.getThreads(), props.getIntervalSeconds(),
                activeFormat.name().toLowerCase(), filePath(activeFormat), scheduler.getTasks());
    }

    public List<MediaRecord> getData(String source, String format) {
        DataFormat dataFormat = format == null ? activeFormat : parseFormat(format);
        if (source != null && aggregator.isUnknownSource(source)) {
            throw new IllegalArgumentException("Неизвестный источник: " + source);
        }
        List<MediaRecord> all = storage.load(dataFormat, filePath(dataFormat));
        if (source == null) {
            return all;
        }

        List<MediaRecord> result = new ArrayList<>();
        for (MediaRecord record : all) {
            if (record.source().equalsIgnoreCase(source)) {
                result.add(record);
            }
        }
        return result;    }

    private List<PollTask> buildTasks(Map<String, List<String>> requested) {
        Map<String, List<String>> chosen =
                (requested == null || requested.isEmpty()) ? props.getSources() : requested;

        Collection<PollTask> tasks;

        if (props.getIntervalSeconds() == 0) {
            tasks = new ArrayList<>();
        } else {
            tasks = new LinkedHashSet<>();
        }

        for (Map.Entry<String, List<String>> entry : chosen.entrySet()) {
            String name = entry.getKey().trim().toLowerCase();
            if (aggregator.isUnknownSource(name)) {
                throw new IllegalArgumentException("Неизвестный источник: " + entry.getKey());
            }
            List<String> queries = entry.getValue();
            if (queries == null || queries.isEmpty()) {
                queries = props.getSources().get(name);
            }
            if (queries == null || queries.isEmpty()) {
                throw new IllegalArgumentException("Для источника " + name + " нет наборов параметров");
            }
            for (String query : queries) {
                if (query == null || query.trim().isEmpty()) {
                    throw new IllegalArgumentException("Пустой параметр запроса для источника " + name);
                }
                tasks.add(new PollTask(name, query.trim()));
            }
        }
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("Не задано ни одного источника");
        }
        return new ArrayList<>(tasks);
    }

    private String filePath(DataFormat format) {
        return props.getFilePath() + "." + format.name().toLowerCase();
    }

    private DataFormat parseFormat(String value) {
        if (value == null) {
            value = props.getFormat();
        }

        try {
            return DataFormat.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Формат должен быть json или csv");
        }
    }

    private boolean parseAppend(String mode) {
        if (mode == null) {
            return props.isAppend();
        }
        return switch (mode.trim().toLowerCase()) {
            case "append" -> true;
            case "create" -> false;
            default -> throw new IllegalArgumentException("Режим должен быть create или append");
        };
    }
}
