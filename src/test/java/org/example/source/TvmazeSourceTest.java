package org.example.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.HttpClientException;
import org.example.http.HttpClientWrapper;
import org.example.model.MediaRecord;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TvmazeSourceTest {

    private final HttpClientWrapper http = mock(HttpClientWrapper.class);
    private final TvmazeSource source = new TvmazeSource(http, new ObjectMapper());

    private static final String SHOW = "{\"show\":{\"name\":\"Girls\",\"url\":\"http://x\",\"premiered\":\"2012-04-15\","
            + "\"rating\":{\"average\":6.9},\"genres\":[\"Drama\",\"Comedy\"],\"image\":{\"medium\":\"http://img\"}}}";

    @Test
    void fetchMapsShowToRecord() {
        when(http.get(contains("q=girls"))).thenReturn("[" + SHOW + "]");

        List<MediaRecord> result = source.fetch("girls", 5);

        assertEquals(1, result.size());
        MediaRecord r = result.getFirst();
        assertEquals("TVmaze", r.source());
        assertEquals("tv-show", r.category());
        assertEquals("Girls", r.fields().get("title"));
        assertEquals(6.9, r.fields().get("rating"));
        assertEquals(List.of("Drama", "Comedy"), r.fields().get("genres"));
        assertEquals("http://img", r.fields().get("image_url"));
    }

    @Test
    void fetchRespectsLimit() {
        when(http.get(anyString())).thenReturn("[" + SHOW + "," + SHOW + "]");
        assertEquals(1, source.fetch("girls", 1).size());
    }

    @Test
    void missingImageGivesEmptyUrl() {
        when(http.get(anyString())).thenReturn("[{\"show\":{\"name\":\"A\"}}]");
        assertEquals("", source.fetch("a", 5).getFirst().fields().get("image_url"));
    }

    @Test
    void notArrayThrows() {
        when(http.get(anyString())).thenReturn("{}");
        assertThrows(DataSourceException.class, () -> source.fetch("a", 5));
    }

    @Test
    void invalidJsonThrows() {
        when(http.get(anyString())).thenReturn("not json");
        assertThrows(DataSourceException.class, () -> source.fetch("a", 5));
    }

    @Test
    void httpErrorThrows() {
        when(http.get(anyString())).thenThrow(new HttpClientException("fail"));
        assertThrows(DataSourceException.class, () -> source.fetch("a", 5));
    }

    @Test
    void sourceName() {
        assertEquals("TVmaze", source.getSourceName());
    }
}
