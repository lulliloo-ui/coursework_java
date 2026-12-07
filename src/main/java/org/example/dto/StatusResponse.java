package org.example.dto;

import org.example.polling.PollTask;

import java.util.List;

public record StatusResponse(boolean running, int threads, int intervalSeconds,
                             String format, String filePath, List<PollTask> tasks) {}
