package org.example.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.HttpClientException;
import org.example.http.HttpClientWrapper;
import org.example.model.MediaRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeezerSourceTest {

    private final HttpClientWrapper http = mock(HttpClientWrapper.class);
    private final DeezerSource source = new DeezerSource(http, new ObjectMapper());

    private static final String BODY = "{\"data\":[{\"title\":\"Lose Yourself\",\"link\":\"http://l\",\"rank\":900,"
            + "\"duration\":320,\"artist\":{\"name\":\"Eminem\"},"
            + "\"album\":{\"id\":1,\"title\":\"8 Mile\",\"cover\":\"http://c\"}}]}";

    @Test
    @SuppressWarnings("unchecked")
    void fetchMapsTrackWithNestedAlbum() {
        when(http.get(contains("limit=3"))).thenReturn(BODY);

        List<MediaRecord> result = source.fetch("eminem", 3);

        assertEquals(1, result.size());
        MediaRecord r = result.getFirst();
        assertEquals("Deezer", r.source());
        assertEquals("music", r.category());
        assertEquals("Lose Yourself", r.fields().get("title"));
        assertEquals("Eminem", r.fields().get("artist"));
        assertEquals(900, r.fields().get("rank"));
        Map<String, Object> album = (Map<String, Object>) r.fields().get("album");
        assertEquals("8 Mile", album.get("title"));
    }

    @Test
    void trackWithoutArtistAndAlbum() {
        when(http.get(anyString())).thenReturn("{\"data\":[{\"title\":\"T\"}]}");
        MediaRecord r = source.fetch("x", 1).getFirst();
        assertEquals("", r.fields().get("artist"));
    }

    @Test
    void noDataListThrows() {
        when(http.get(anyString())).thenReturn("{}");
        assertThrows(DataSourceException.class, () -> source.fetch("x", 1));
    }

    @Test
    void invalidJsonThrows() {
        when(http.get(anyString())).thenReturn("oops");
        assertThrows(DataSourceException.class, () -> source.fetch("x", 1));
    }

    @Test
    void httpErrorThrows() {
        when(http.get(anyString())).thenThrow(new HttpClientException("fail"));
        assertThrows(DataSourceException.class, () -> source.fetch("x", 1));
    }

    @Test
    void sourceName() {
        assertEquals("Deezer", source.getSourceName());
    }
}
