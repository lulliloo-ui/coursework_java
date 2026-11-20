package org.example.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.cli.CommandLineApp;
import org.example.http.ApiHttpClient;
import org.example.http.HttpClientWrapper;
import org.example.model.DataFormat;
import org.example.service.Aggregator;
import org.example.source.*;
import org.example.storage.*;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AppFactory {

    public CommandLineApp createApp() {
        ObjectMapper mapper = createMapper(false);
        ObjectMapper prettyMapper = createMapper(true);
        HttpClientWrapper httpClient = new ApiHttpClient();

        List<DataSource> sourceList = List.of(
                new TvmazeSource(httpClient, mapper),
                new DeezerSource(httpClient, mapper),
                new NagerDateSource(httpClient, mapper)
        );
        Map<String, DataSource> sources = new HashMap<>();
        for (DataSource s : sourceList) {
            sources.put(s.getSourceName().toLowerCase(), s);
        }

        Map<String, String> queries = Map.of(
                "tvmaze", "breaking bad",
                "deezer", "eminem",
                "nager.date", "US"
        );

        Aggregator aggregator = new Aggregator(sources, queries);

        Map<DataFormat, DataStorage> storages = new EnumMap<>(DataFormat.class);
        storages.put(DataFormat.JSON, new JsonDataStorage(prettyMapper));
        storages.put(DataFormat.CSV, new CsvDataStorage(mapper));

        return new CommandLineApp(aggregator, storages);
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
