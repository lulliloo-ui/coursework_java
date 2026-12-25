package org.example.polling;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.example.http.HttpClientException;
import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import org.example.service.Aggregator;
import org.example.source.DataSourceException;
import org.example.storage.StorageException;
import org.example.storage.SynchronizedStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.net.http.HttpTimeoutException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PollTaskRunnerTest {

    private final Aggregator aggregator = mock(Aggregator.class);
    private final SynchronizedStorage storage = mock(SynchronizedStorage.class);
    private final PollTaskRunner runner = new PollTaskRunner(aggregator, storage);
    private final PollSettings settings = new PollSettings(DataFormat.JSON, "x.json", 5);
    private final PollTask task = new PollTask("deezer", "rock");

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private Logger logger;

    @BeforeEach
    void attachAppender() {
        logger = (Logger) LoggerFactory.getLogger("polling");
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        logger.detachAppender(appender);
    }

    private List<String> logLines() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    @Test
    void successSavesRecordsAndLogsStartAndEnd() {
        List<MediaRecord> records = List.of(new MediaRecord("Deezer", "music", "rock", Instant.now(), Map.of()));
        when(aggregator.poll("deezer", "rock", 5)).thenReturn(records);

        runner.run(task, settings);

        verify(storage).save(eq(DataFormat.JSON), anyList(), eq("x.json"), eq(true));
        List<String> lines = logLines();
        assertEquals(2, lines.size());
        assertEquals("[START] deezer query=rock", lines.get(0));
        assertTrue(lines.get(1).startsWith("[END] deezer query=rock OK"));
    }

    @Test
    void emptyResultIsNotSaved() {
        when(aggregator.poll("deezer", "rock", 5)).thenReturn(List.of());

        runner.run(task, settings);

        verifyNoInteractions(storage);
        assertTrue(logLines().get(1).contains("OK records=0"));
    }

    @Test
    void errorIsLoggedAndNothingSaved() {
        when(aggregator.poll("deezer", "rock", 5)).thenThrow(new DataSourceException("boom"));

        runner.run(task, settings);

        verifyNoInteractions(storage);
        assertEquals(2, logLines().size());
        assertTrue(logLines().get(1).contains("ERROR (DataSource): boom"));    }

    @Test
    void timeoutIsRecognizedThroughCauseChain() {
        DataSourceException error = new DataSourceException("slow",
                new HttpClientException("http", new HttpTimeoutException("timed out")));
        when(aggregator.poll("deezer", "rock", 5)).thenThrow(error);

        runner.run(task, settings);

        assertTrue(logLines().get(1).contains("TIMEOUT"));
    }

    @Test
    void storageFailureStillWritesEnd() {
        List<MediaRecord> records = List.of(new MediaRecord("Deezer", "music", "rock", Instant.now(), Map.of()));
        when(aggregator.poll(anyString(), anyString(), org.mockito.ArgumentMatchers.anyInt())).thenReturn(records);

        org.mockito.Mockito.doThrow(new StorageException("disk"))
                .when(storage).save(eq(DataFormat.JSON), anyList(), anyString(), anyBoolean());

        runner.run(task, settings);

        assertTrue(logLines().get(1).startsWith("[END]"));
        assertTrue(logLines().get(1).contains("ERROR (Storage): disk"));
    }
}
