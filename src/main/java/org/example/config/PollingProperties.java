package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "polling")
public class PollingProperties {

    private int threads = 3;
    private int intervalSeconds = 10;
    private String format = "json";
    private String filePath = "data/results";
    private boolean append = false;
    private int limit = 5;
    private Map<String, List<String>> sources = new LinkedHashMap<>();

    public int getThreads() { return threads; }
    public void setThreads(int threads) { this.threads = threads; }
    public int getIntervalSeconds() { return intervalSeconds; }
    public void setIntervalSeconds(int intervalSeconds) { this.intervalSeconds = intervalSeconds; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public boolean isAppend() { return append; }
    public void setAppend(boolean append) { this.append = append; }
    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }
    public Map<String, List<String>> getSources() { return sources; }
    public void setSources(Map<String, List<String>> sources) { this.sources = sources; }
}
