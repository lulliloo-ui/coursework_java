package org.example.service;

import org.example.model.MediaRecord;
import org.example.source.DataSource;
import org.example.source.DataSourceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Aggregator {

    private static final Logger log = LoggerFactory.getLogger(Aggregator.class);

    private final Map<String, DataSource> sources;
    private final Map<String, String> defaultQueries;

    public Aggregator(Map<String, DataSource> sources, Map<String, String> defaultQueries) {
        this.sources = sources;
        this.defaultQueries = defaultQueries;
    }

    public String defaultQuery(String sourceName) {
        return defaultQueries.getOrDefault(sourceName.toLowerCase(), "");
    }

    public List<MediaRecord> poll(String sourceName, String query, int limit) {
        DataSource source = sources.get(sourceName.toLowerCase());
        if (source == null) {
            throw new IllegalArgumentException("Источник не найден: " + sourceName);
        }
        return source.fetch(query, limit);
    }

    public List<MediaRecord> pollAll(List<String> sourceNames, int limit) {
        List<MediaRecord> allRecords = new ArrayList<>();

        for (String sourceName : sourceNames) {
            String query = defaultQuery(sourceName);
            String description = sourceName + " query=" + query;

            log.info("[START] {}", description);
            try {
                List<MediaRecord> records = poll(sourceName, query, limit);
                allRecords.addAll(records);
                log.info("[END] {} OK records={}", description, records.size());
            } catch (IllegalArgumentException | DataSourceException e) {
                log.error("[END] {} ERROR {}", description, e.getMessage());
            }
        }

        return allRecords;
    }
}