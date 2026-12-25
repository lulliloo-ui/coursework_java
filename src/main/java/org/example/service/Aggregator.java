package org.example.service;

import org.example.model.MediaRecord;
import org.example.source.DataSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Aggregator {

    private final Map<String, DataSource> sources = new HashMap<>();

    public Aggregator(List<DataSource> sourceList) {
        for (DataSource s : sourceList) {
            sources.put(s.getSourceName().toLowerCase(), s);
        }
    }

    public boolean isUnknownSource(String sourceName) {
        return sourceName == null || !sources.containsKey(sourceName.toLowerCase());
    }

    public List<MediaRecord> poll(String sourceName, String query, int limit) {
        DataSource source = sourceName == null ? null : sources.get(sourceName.toLowerCase());
        if (source == null) {
            throw new IllegalArgumentException("Источник не найден: " + sourceName);
        }
        return source.fetch(query, limit);
    }
}
