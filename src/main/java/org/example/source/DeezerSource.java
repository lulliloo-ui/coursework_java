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

public class DeezerSource implements DataSource {

    private final HttpClientWrapper httpClient;
    private final ObjectMapper objectMapper;
    private static final String BASE_URL = "https://api.deezer.com/search?q=";

    public DeezerSource(HttpClientWrapper httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSourceName() {
        return "Deezer";
    }

    private String buildUrl(String query, int limit) {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return BASE_URL + encodedQuery + "&limit=" + limit;
    }

    private List<MediaRecord> parseTracks(JsonNode root, String query) {
        List<MediaRecord> result = new ArrayList<>();
        JsonNode dataArray = root.get("data");
        if (dataArray == null || !dataArray.isArray()) {
            throw new DataSourceException("В ответе Deezer нет списка data");
        }
        for (JsonNode track : dataArray) {
            result.add(mapTrack(track, query));
        }
        return result;
    }

    private MediaRecord mapTrack(JsonNode track, String query) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", JsonUtils.text(track.get("title")));
        fields.put("url", JsonUtils.text(track.get("link")));
        fields.put("rank", JsonUtils.integer(track.get("rank")));
        fields.put("duration", JsonUtils.integer(track.get("duration")));

        JsonNode artist = track.get("artist");
        fields.put("artist", JsonUtils.text(artist != null ? artist.get("name") : null));

        JsonNode album = track.get("album");
        if (album != null) {
            Map<String, Object> albumInfo = new LinkedHashMap<>();
            albumInfo.put("id", JsonUtils.integer(album.get("id")));
            albumInfo.put("title", JsonUtils.text(album.get("title")));
            albumInfo.put("cover_url", JsonUtils.text(album.get("cover")));
            fields.put("album", albumInfo);
        }

        return new MediaRecord(getSourceName(), "music", query, Instant.now(), fields);
    }

    @Override
    public List<MediaRecord> fetch(String query, int limit) {
        try {
            String url = buildUrl(query, limit);

            String jsonResponse = httpClient.get(url);

            JsonNode root = objectMapper.readTree(jsonResponse);

            return parseTracks(root, query);

        } catch (JsonProcessingException e) {
            throw new DataSourceException("Не удалось разобрать ответ Deezer: " + e.getMessage(), e);
        } catch (HttpClientException e) {
            throw new DataSourceException("Ошибка при запросе к Deezer: " + e.getMessage(), e);
        }
    }
}
