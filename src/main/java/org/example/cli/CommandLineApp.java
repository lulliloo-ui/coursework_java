package org.example.cli;

import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import org.example.service.Aggregator;
import org.example.source.DataSourceException;
import org.example.storage.DataStorage;
import org.example.storage.StorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CommandLineApp {

    private static final Logger log = LoggerFactory.getLogger(CommandLineApp.class);

    private final Aggregator aggregator;
    private final Map<DataFormat, DataStorage> storages;

    public CommandLineApp(Aggregator aggregator, Map<DataFormat, DataStorage> storages) {
        this.aggregator = aggregator;
        this.storages = storages;
    }

    public void execute(Command command) {
        if (command.getMode() == Command.Mode.POLL) {
            poll(command);
        } else {
            print(command);
        }
    }

    private void poll(Command command) {
        List<MediaRecord> allRecords = new ArrayList<>();

        for (String sourceName : command.getSources()) {
            String query = aggregator.defaultQuery(sourceName);
            String description = sourceName + " query=" + query;

            log.info("[START] {}", description);
            try {
                List<MediaRecord> records = aggregator.poll(sourceName, query, command.getLimit());
                allRecords.addAll(records);
                log.info("[END] {} OK records={}", description, records.size());
            } catch (IllegalArgumentException | DataSourceException e) {
                log.error("[END] {} ERROR {}", description, e.getMessage());
            }
        }

        if (allRecords.isEmpty()) {
            System.out.println("Нет данных для сохранения.");
            return;
        }

        try {
            storages.get(command.getFormat())
                    .save(allRecords, command.getFilePath(), command.isAppend());
            log.info("Сохранено в {}", command.getFilePath());
        } catch (StorageException e) {
            log.error("Ошибка сохранения: {}", e.getMessage());
        }
    }

    private void print(Command command) {
        List<MediaRecord> records;
        try {
            records = storages.get(command.getFormat()).load(command.getFilePath());
        } catch (StorageException e) {
            log.error("Ошибка чтения: {}", e.getMessage());
            return;
        }

        if (command.getSourceFilter() != null) {
            records.removeIf(r -> !r.source().equalsIgnoreCase(command.getSourceFilter()));
        }

        if (records.isEmpty()) {
            System.out.println("Записей не найдено.");
            return;
        }

        System.out.println("Записей: " + records.size());
        for (MediaRecord r : records) {
            System.out.println("---");
            System.out.println("Источник: " + r.source());
            System.out.println("Категория: " + r.category());
            System.out.println("Запрос: " + r.query());
            r.fields().forEach((k, v) -> System.out.println("  " + k + ": " + v));
        }
    }
}