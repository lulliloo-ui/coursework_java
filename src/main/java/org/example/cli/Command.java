package org.example.cli;

import org.example.model.DataFormat;

import java.util.List;

public record Command(Mode mode, List<String> sources, DataFormat format, boolean append, String filePath,
                      String sourceFilter, int limit) {
    public enum Mode {POLL, PRINT}

}