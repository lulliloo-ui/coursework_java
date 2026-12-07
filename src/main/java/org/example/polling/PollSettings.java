package org.example.polling;

import org.example.model.DataFormat;

public record PollSettings(DataFormat format, String filePath, int limit) {}
