package org.example.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.MediaRecord;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class JsonDataStorage implements DataStorage {

    private final ObjectMapper objectMapper;

    public JsonDataStorage(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void save(List<MediaRecord> records, String filePath, boolean append) {
        try {
            File file = new File(filePath);
            List<MediaRecord> existingRecords = new ArrayList<>();

            if (append && file.exists()) {
                existingRecords = load(filePath);
            }

            existingRecords.addAll(records);

            objectMapper.writeValue(file, existingRecords);

        } catch (IOException e) {
            throw new StorageException("Ошибка при сохранении в JSON: " + e.getMessage(), e);
        }
    }

    @Override
    public List<MediaRecord> load(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                return new ArrayList<>();
            }

            return objectMapper.readValue(file, new TypeReference<List<MediaRecord>>() {});

        } catch (IOException e) {
            throw new StorageException("Ошибка при чтении JSON: " + e.getMessage(), e);
        }
    }
}
