package org.example.polling;

import org.example.model.MediaRecord;
import org.example.service.Aggregator;
import org.example.source.DataSourceException;
import org.example.storage.StorageException;
import org.example.storage.SynchronizedStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.http.HttpTimeoutException;
import java.util.List;

@Component
public class PollTaskRunner {

    private static final Logger pollLog = LoggerFactory.getLogger("polling");

    private final Aggregator aggregator;
    private final SynchronizedStorage storage;

    public PollTaskRunner(Aggregator aggregator, SynchronizedStorage storage) {
        this.aggregator = aggregator;
        this.storage = storage;
    }

    public void run(PollTask task, PollSettings settings) {
        String description = task.source() + " query=" + task.query();
        pollLog.info("[START] {}", description);

        String result;
        try {
            List<MediaRecord> records = aggregator.poll(task.source(), task.query(), settings.limit());
            if (!records.isEmpty()) {
                storage.save(settings.format(), records, settings.filePath(), true);
            }
            result = "OK records=" + records.size();
        } catch (DataSourceException e) {
            boolean isTimeout = isTimeout(e) || e.getMessage().toLowerCase().contains("timeout");
            result = (isTimeout ? "TIMEOUT" : "ERROR") + " (DataSource): " + e.getMessage();
        } catch (StorageException e) {
            result = "ERROR (Storage): " + e.getMessage();
        }

        pollLog.info("[END] {} {}", description, result);
    }

    private boolean isTimeout(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
