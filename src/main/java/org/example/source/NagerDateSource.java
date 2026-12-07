package org.example.source;

import org.example.http.HttpClientException;
import org.example.http.HttpClientWrapper;
import org.example.model.MediaRecord;
import org.example.util.JsonUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NagerDateSource implements DataSource {

    private final HttpClientWrapper httpClient;
    private final ObjectMapper objectMapper;
    private static final String BASE_URL = "https://date.nager.at/api/v3/publicholidays/2026/";

    public NagerDateSource(HttpClientWrapper httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSourceName() {
        return "Nager.Date";
    }

    private String buildUrl(String query) {
        return BASE_URL + query.trim().toUpperCase();
    }

    private List<MediaRecord> parseHolidays(JsonNode root, String query, int limit) {
        List<MediaRecord> result = new ArrayList<>();
        if (root == null || !root.isArray()) {
            throw new DataSourceException("Nager.Date вернул не список праздников");
        }

        int actualLimit = Math.min(root.size(), limit);
        for (int i = 0; i < actualLimit; i++) {
            result.add(mapHoliday(root.get(i), query));
        }
        return result;
    }

    private MediaRecord mapHoliday(JsonNode holiday, String query) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("localName", JsonUtils.text(holiday.get("localName")));
        fields.put("name", JsonUtils.text(holiday.get("name")));
        fields.put("date", JsonUtils.text(holiday.get("date")));
        fields.put("countryCode", JsonUtils.text(holiday.get("countryCode")));

        List<String> types = new ArrayList<>();
        JsonNode typesNode = holiday.path("types");
        if (typesNode.isArray()) {
            for (JsonNode type : typesNode) {
                types.add(type.asText());
            }
        }
        fields.put("types", types);

        return new MediaRecord(getSourceName(), "holiday", query, Instant.now(), fields);
    }

    @Override
    public List<MediaRecord> fetch(String query, int limit) {
        try {
            String url = buildUrl(query);
            String jsonResponse = httpClient.get(url);
            JsonNode root = objectMapper.readTree(jsonResponse);
            return parseHolidays(root, query, limit);
        } catch (JsonProcessingException e) {
            throw new DataSourceException("Не удалось разобрать ответ Nager.Date: " + e.getMessage(), e);
        } catch (HttpClientException e) {
            throw new DataSourceException("Ошибка при запросе к Nager.Date: " + e.getMessage(), e);
        }
    }
}
