package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.http.ApiHttpClient;
import org.example.http.HttpClientWrapper;
import org.example.model.DataFormat;
import org.example.service.Aggregator;
import org.example.source.DataSource;
import org.example.source.DeezerSource;
import org.example.source.NagerDateSource;
import org.example.source.TvmazeSource;
import org.example.storage.CsvDataStorage;
import org.example.storage.DataStorage;
import org.example.storage.JsonDataStorage;
import org.example.storage.SynchronizedStorage;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class BeanConfig {

    @Bean
    public HttpClientWrapper httpClient() {
        return new ApiHttpClient();
    }

    @Bean
    public DataSource tvmazeSource(HttpClientWrapper httpClient) {
        return new TvmazeSource(httpClient, new ObjectMapper());
    }

    @Bean
    public DataSource deezerSource(HttpClientWrapper httpClient) {
        return new DeezerSource(httpClient, new ObjectMapper());
    }

    @Bean
    public DataSource nagerDateSource(HttpClientWrapper httpClient) {
        return new NagerDateSource(httpClient, new ObjectMapper());
    }

    @Bean
    public Aggregator aggregator(List<DataSource> sources) {
        return new Aggregator(sources);
    }

    @Bean
    public SynchronizedStorage synchronizedStorage() {
        Map<DataFormat, DataStorage> storages = new EnumMap<>(DataFormat.class);
        storages.put(DataFormat.JSON, new JsonDataStorage(createMapper(true)));
        storages.put(DataFormat.CSV, new CsvDataStorage(createMapper(false)));
        return new SynchronizedStorage(storages);
    }

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService pollingPool(PollingProperties props) {
        AtomicInteger counter = new AtomicInteger(1);
        ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(
                props.getThreads(), r -> new Thread(r, "poll-" + counter.getAndIncrement()));
        pool.setRemoveOnCancelPolicy(true);
        return pool;
    }

    private ObjectMapper createMapper(boolean pretty) {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        if (pretty) {
            mapper.enable(SerializationFeature.INDENT_OUTPUT);
        }
        return mapper;
    }
}
