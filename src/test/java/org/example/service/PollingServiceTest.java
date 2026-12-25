package org.example.service;

import org.example.config.PollingProperties;
import org.example.dto.StartRequest;
import org.example.dto.StatusResponse;
import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import org.example.polling.PollTask;
import org.example.polling.PollTaskRunner;
import org.example.polling.PollingScheduler;
import org.example.storage.SynchronizedStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PollingServiceTest {

    private final PollingProperties props = new PollingProperties();
    private final Aggregator aggregator = mock(Aggregator.class);
    private final PollingScheduler scheduler = mock(PollingScheduler.class);
    private final PollTaskRunner runner = mock(PollTaskRunner.class);
    private final SynchronizedStorage storage = mock(SynchronizedStorage.class);
    private PollingService service;

    @SuppressWarnings("unchecked")
    private final ArgumentCaptor<List<PollTask>> tasksCaptor = ArgumentCaptor.forClass(List.class);

    @BeforeEach
    void setUp() {
        Map<String, List<String>> sources = new LinkedHashMap<>();
        sources.put("tvmaze", List.of("girls", "lost"));
        sources.put("deezer", List.of("rock", "jazz"));
        props.setSources(sources);
        props.setFilePath("data/results");
        props.setFormat("json");
        props.setAppend(false);
        props.setThreads(3);
        props.setIntervalSeconds(10);

        when(aggregator.isUnknownSource(anyString())).thenReturn(true);

        when(aggregator.isUnknownSource("tvmaze")).thenReturn(false);
        when(aggregator.isUnknownSource("deezer")).thenReturn(false);
        when(aggregator.isUnknownSource("nager.date")).thenReturn(false);

        service = new PollingService(props, aggregator, scheduler, runner, storage);
    }

    private MediaRecord record(String source) {
        return new MediaRecord(source, "c", "q", Instant.now(), Map.of());
    }

    @Test
    void startWithoutBodyUsesConfig() {
        service.start(null);

        verify(scheduler).start(tasksCaptor.capture(), any());
        assertEquals(List.of(
                new PollTask("tvmaze", "girls"),
                new PollTask("tvmaze", "lost"),
                new PollTask("deezer", "rock"),
                new PollTask("deezer", "jazz")
        ), tasksCaptor.getValue());

        verify(storage).reset("data/results.json");
    }

    @Test
    void customSourcesReplaceConfigAndAppendKeepsFile() {
        StartRequest request = new StartRequest(Map.of("deezer", List.of("pop")), "csv", "append");

        service.start(request);

        verify(scheduler).start(tasksCaptor.capture(), any());
        assertEquals(List.of(new PollTask("deezer", "pop")), tasksCaptor.getValue());

        verify(storage, never()).reset(anyString());
    }

    @Test
    void emptyListFallsBackToConfigForThatSource() {
        service.start(new StartRequest(Map.of("tvmaze", List.of()), null, null));

        verify(scheduler).start(tasksCaptor.capture(), any());
        assertEquals(2, tasksCaptor.getValue().size());
    }

    @Test
    void taskActionCallsRunner() {
        service.start(null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.function.Consumer<PollTask>> actionCaptor = ArgumentCaptor.forClass(
                java.util.function.Consumer.class);
        verify(scheduler).start(any(), actionCaptor.capture());

        PollTask task = new PollTask("deezer", "rock");
        actionCaptor.getValue().accept(task);

        verify(runner).run(any(), any());
    }

    @Test
    void invalidRequestsGiveIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.start(new StartRequest(Map.of("nope", List.of("x")), null, null)));

        assertThrows(IllegalArgumentException.class,
                () -> service.start(new StartRequest(null, "xml", null)));

        assertThrows(IllegalArgumentException.class,
                () -> service.start(new StartRequest(null, null, "replace")));

        assertThrows(IllegalArgumentException.class,
                () -> service.start(new StartRequest(Map.of("deezer", List.of(" ")), null, null)));

        assertThrows(IllegalArgumentException.class,
                () -> service.start(new StartRequest(Map.of("zzz", List.of()), null, null)));

        verify(scheduler, never()).start(any(), any());
    }

    @Test
    void emptyConfigGivesIllegalArgument() {
        props.setSources(new LinkedHashMap<>());
        assertThrows(IllegalArgumentException.class, () -> service.start(null));
    }

    @Test
    void startWhenRunningThrowsConflict() {
        when(scheduler.isRunning()).thenReturn(true);

        assertThrows(AlreadyRunningException.class, () -> service.start(null));
        verify(storage, never()).reset(anyString());
    }

    @Test
    void stopStopsScheduler() {
        service.stop();
        verify(scheduler).stop();
    }

    @Test
    void statusReflectsSchedulerAndConfig() {
        props.setThreads(4);
        props.setIntervalSeconds(7);
        when(scheduler.isRunning()).thenReturn(true);
        when(scheduler.getTasks()).thenReturn(List.of(new PollTask("deezer", "rock")));

        StatusResponse status = service.status();

        assertTrue(status.running());
        assertEquals(4, status.threads());
        assertEquals(7, status.intervalSeconds());
        assertEquals("json", status.format());
        assertEquals("data/results.json", status.filePath());
        assertEquals(1, status.tasks().size());
    }

    @Test
    void getDataFiltersBySource() {
        when(storage.load(DataFormat.JSON, "data/results.json"))
                .thenReturn(List.of(record("Deezer"), record("TVmaze")));

        assertEquals(2, service.getData(null, null).size());
        assertEquals(1, service.getData("deezer", null).size());
    }

    @Test
    void getDataWithFormatAndUnknownSource() {
        when(storage.load(DataFormat.CSV, "data/results.csv")).thenReturn(List.of());
        assertTrue(service.getData(null, "csv").isEmpty());

        assertThrows(IllegalArgumentException.class, () -> service.getData("nope", null));
        assertThrows(IllegalArgumentException.class, () -> service.getData(null, "xml"));
    }
}
