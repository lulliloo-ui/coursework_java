package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.model.MediaRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тесты JsonDataStorage и CsvDataStorage на временных файлах. */
class StorageTest {

    @TempDir
    Path dir;

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final JsonDataStorage json = new JsonDataStorage(mapper);
    private final CsvDataStorage csv = new CsvDataStorage(mapper);

    private MediaRecord record(String title) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", title);
        fields.put("genres", List.of("a", "b"));
        return new MediaRecord("Deezer", "music", "q", Instant.parse("2026-01-01T10:00:00Z"), fields);
    }

    @Test
    void jsonSaveAndLoad() {
        String path = dir.resolve("a.json").toString();
        json.save(List.of(record("one")), path, false);

        List<MediaRecord> loaded = json.load(path);

        assertEquals(1, loaded.size());
        assertEquals("one", loaded.get(0).fields().get("title"));
        assertEquals(Instant.parse("2026-01-01T10:00:00Z"), loaded.get(0).timestamp());
    }

    @Test
    void jsonAppendAndOverwrite() {
        String path = dir.resolve("a.json").toString();
        json.save(List.of(record("one")), path, false);
        json.save(List.of(record("two")), path, true);
        assertEquals(2, json.load(path).size());

        json.save(List.of(record("three")), path, false);
        assertEquals(1, json.load(path).size());
    }

    @Test
    void jsonLoadMissingFileGivesEmptyList() {
        assertTrue(json.load(dir.resolve("none.json").toString()).isEmpty());
    }

    @Test
    void jsonLoadCorruptedFileThrows() throws Exception {
        Path file = dir.resolve("bad.json");
        Files.writeString(file, "not json");
        assertThrows(StorageException.class, () -> json.load(file.toString()));
    }

    @Test
    void jsonSaveToMissingFolderThrows() {
        String path = dir.resolve("no/such/folder/a.json").toString();
        assertThrows(StorageException.class, () -> json.save(List.of(record("x")), path, false));
    }

    @Test
    void csvSaveAndLoad() {
        String path = dir.resolve("a.csv").toString();
        csv.save(List.of(record("one")), path, false);

        List<MediaRecord> loaded = csv.load(path);

        assertEquals(1, loaded.size());
        assertEquals("Deezer", loaded.get(0).source());
        assertEquals("one", loaded.get(0).fields().get("title"));
        assertEquals(List.of("a", "b"), loaded.get(0).fields().get("genres"));
    }

    @Test
    void csvAppendWritesHeaderOnlyOnce() {
        String path = dir.resolve("a.csv").toString();
        csv.save(List.of(record("one")), path, true);
        csv.save(List.of(record("two")), path, true);
        assertEquals(2, csv.load(path).size());
    }

    @Test
    void csvLoadMissingFileThrows() {
        assertThrows(StorageException.class, () -> csv.load(dir.resolve("none.csv").toString()));
    }

    @Test
    void csvSaveToMissingFolderThrows() {
        String path = dir.resolve("no/such/folder/a.csv").toString();
        assertThrows(StorageException.class, () -> csv.save(List.of(record("x")), path, false));
    }
}
