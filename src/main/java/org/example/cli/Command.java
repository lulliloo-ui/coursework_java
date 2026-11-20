package org.example.cli;

import org.example.model.DataFormat;

import java.util.List;

public class Command {
    public enum Mode { POLL, PRINT }

    private final Mode mode;
    private final List<String> sources;
    private final DataFormat format;
    private final boolean append;
    private final String filePath;
    private final String sourceFilter;
    private final int limit;

    public Command(Mode mode, List<String> sources, DataFormat format, boolean append, String filePath, String sourceFilter, int limit) {
        this.mode = mode;
        this.sources = sources;
        this.format = format;
        this.append = append;
        this.filePath = filePath;
        this.sourceFilter = sourceFilter;
        this.limit = limit;
    }

    public Mode getMode() {
        return mode;
    }

    public List<String> getSources() {
        return sources;
    }

    public DataFormat getFormat() {
        return format;
    }

    public boolean isAppend() {
        return append;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getSourceFilter() {
        return sourceFilter;
    }

    public int getLimit() {
        return limit;
    }
}