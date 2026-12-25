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
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NagerDateSourceTest {

    private final HttpClientWrapper http = mock(HttpClientWrapper.class);
    private final NagerDateSource source = new NagerDateSource(http, new ObjectMapper());

    private static final String HOLIDAY = "{\"date\":\"2026-01-01\",\"localName\":\"Neujahr\","
            + "\"name\":\"New Year's Day\",\"countryCode\":\"DE\",\"types\":[\"Public\"]}";

    @Test
    void fetchMapsHolidayAndNormalizesCountryCode() {
        when(http.get(endsWith("/DE"))).thenReturn("[" + HOLIDAY + "]");

        List<MediaRecord> result = source.fetch(" de ", 5);

        assertEquals(1, result.size());
        MediaRecord r = result.getFirst();
        assertEquals("Nager.Date", r.source());
        assertEquals("holiday", r.category());
        assertEquals("Neujahr", r.fields().get("localName"));
        assertEquals(List.of("Public"), r.fields().get("types"));
    }

    @Test
    void fetchRespectsLimit() {
        when(http.get(anyString())).thenReturn("[" + HOLIDAY + "," + HOLIDAY + "]");
        assertEquals(1, source.fetch("DE", 1).size());
    }

    @Test
    void notArrayThrows() {
        when(http.get(anyString())).thenReturn("{}");
        assertThrows(DataSourceException.class, () -> source.fetch("DE", 1));
    }

    @Test
    void invalidJsonThrows() {
        when(http.get(anyString())).thenReturn("oops");
        assertThrows(DataSourceException.class, () -> source.fetch("DE", 1));
    }

    @Test
    void httpErrorThrows() {
        when(http.get(anyString())).thenThrow(new HttpClientException("fail"));
        assertThrows(DataSourceException.class, () -> source.fetch("DE", 1));
    }

    @Test
    void sourceName() {
        assertEquals("Nager.Date", source.getSourceName());
    }
}
