package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SynchronizedStorageTest {

    @TempDir
    Path dir;

    private SynchronizedStorage storage;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        Map<DataFormat, DataStorage> map = new EnumMap<>(DataFormat.class);
        map.put(DataFormat.JSON, new JsonDataStorage(mapper));
        map.put(DataFormat.CSV, new CsvDataStorage(mapper));
        storage = new SynchronizedStorage(map);
    }

    private List<MediaRecord> oneRecord() {
        return List.of(new MediaRecord("Deezer", "music", "q", Instant.now(), Map.of("title", "t")));
    }

    private void concurrentSaves(DataFormat format, String path) throws Exception {
        int threads = 8;
        int perThread = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                startSignal.await();
                for (int j = 0; j < perThread; j++) {
                    storage.save(format, oneRecord(), path, true);
                }
                return null;
            }));
        }
        startSignal.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertEquals(threads * perThread, storage.load(format, path).size());
    }

    @Test
    void concurrentJsonSavesLoseNothing() throws Exception {
        concurrentSaves(DataFormat.JSON, dir.resolve("sub/out.json").toString());
    }

    @Test
    void concurrentCsvSavesLoseNothing() throws Exception {
        concurrentSaves(DataFormat.CSV, dir.resolve("out.csv").toString());
    }

    @Test
    void loadMissingFileGivesEmptyList() {
        assertTrue(storage.load(DataFormat.JSON, dir.resolve("none.json").toString()).isEmpty());
    }

    @Test
    void resetDeletesFile() {
        String path = dir.resolve("a.json").toString();
        storage.save(DataFormat.JSON, oneRecord(), path, false);
        assertTrue(Files.exists(Path.of(path)));

        storage.reset(path);

        assertFalse(Files.exists(Path.of(path)));
        storage.reset(path); // повторный reset не падает
    }

    @Test
    void saveWithoutParentFolder() {
        String path = "sync-test-" + System.nanoTime() + ".json";
        try {
            storage.save(DataFormat.JSON, oneRecord(), path, false);
            assertEquals(1, storage.load(DataFormat.JSON, path).size());
        } finally {
            storage.reset(path);
        }
    }
}
