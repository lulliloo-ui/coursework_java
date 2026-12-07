package org.example.source;

import org.example.http.HttpClientException;
import org.example.http.HttpClientWrapper;
import org.example.model.MediaRecord;
import org.example.util.JsonUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TvmazeSource implements DataSource {

    private final HttpClientWrapper httpClient;
    private final ObjectMapper objectMapper;
    private static final String BASE_URL = "https://api.tvmaze.com/search/shows?q=";

    public TvmazeSource(HttpClientWrapper httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSourceName() {
        return "TVmaze";
    }

    private String buildUrl(String query) {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return BASE_URL + encodedQuery;
    }

    private List<MediaRecord> parseShows(JsonNode root, String query, int limit) {
        List<MediaRecord> result = new ArrayList<>();
        if (root == null || !root.isArray()) {
            throw new DataSourceException("TVmaze вернул не массив");
        }

        int actualLimit = Math.min(root.size(), limit);
        for (int i = 0; i < actualLimit; i++) {
            JsonNode item = root.get(i);
            JsonNode show = item.get("show");
            if (show != null) {
                result.add(mapShow(show, query));
            }
        }
        return result;
    }

    private MediaRecord mapShow(JsonNode show, String query) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", JsonUtils.text(show.get("name")));
        fields.put("url", JsonUtils.text(show.get("url")));
        fields.put("premiered", JsonUtils.text(show.get("premiered")));
        fields.put("rating", JsonUtils.number(show.path("rating").get("average")));

        List<String> genres = new ArrayList<>();
        JsonNode genresNode = show.path("genres");
        if (genresNode.isArray()) {
            for (JsonNode g : genresNode) {
                genres.add(g.asText());
            }
        }
        fields.put("genres", genres);

        JsonNode image = show.path("image");
        if (image.isObject() && image.has("medium")) {
            fields.put("image_url", JsonUtils.text(image.get("medium")));
        } else {
            fields.put("image_url", "");
        }

        return new MediaRecord(getSourceName(), "tv-show", query, Instant.now(), fields);
    }

    @Override
    public List<MediaRecord> fetch(String query, int limit) {
        try {
            String url = buildUrl(query);
            String jsonResponse = httpClient.get(url);
            JsonNode root = objectMapper.readTree(jsonResponse);
            return parseShows(root, query, limit);
        } catch (JsonProcessingException e) {
            throw new DataSourceException("Не удалось разобрать ответ TVmaze: " + e.getMessage(), e);
        } catch (HttpClientException e) {
            throw new DataSourceException("Ошибка при запросе к TVmaze: " + e.getMessage(), e);
        }
    }
}
