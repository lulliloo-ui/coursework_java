package org.example.service;

import org.example.model.MediaRecord;
import org.example.source.DataSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AggregatorTest {

    private final DataSource source = mock(DataSource.class);
    private Aggregator aggregator;

    private void init() {
        when(source.getSourceName()).thenReturn("TVmaze");
        aggregator = new Aggregator(List.of(source));
    }

    @Test
    void pollDelegatesToSourceIgnoringCase() {
        init();
        List<MediaRecord> expected = List.of(new MediaRecord("TVmaze", "tv-show", "q", Instant.now(), Map.of()));
        when(source.fetch("girls", 3)).thenReturn(expected);

        assertEquals(expected, aggregator.poll("TVMAZE", "girls", 3));
    }

    @Test
    void unknownSourceThrows() {
        init();
        assertThrows(IllegalArgumentException.class, () -> aggregator.poll("nope", "q", 1));
        assertThrows(IllegalArgumentException.class, () -> aggregator.poll(null, "q", 1));
    }

    @Test
    void hasSource() {
        init();
        assertFalse(aggregator.isUnknownSource("tvmaze"));
        assertTrue(aggregator.isUnknownSource("nope"));
        assertTrue(aggregator.isUnknownSource(null));
    }
}
