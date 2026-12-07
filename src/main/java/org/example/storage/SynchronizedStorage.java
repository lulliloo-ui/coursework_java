package org.example.storage;

import org.example.model.DataFormat;
import org.example.model.MediaRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SynchronizedStorage {

    private final Map<DataFormat, DataStorage> storages;

    public SynchronizedStorage(Map<DataFormat, DataStorage> storages) {
        this.storages = storages;
    }

    public synchronized void save(DataFormat format, List<MediaRecord> records, String filePath, boolean append) {
        createParentDirectory(filePath);
        storages.get(format).save(records, filePath, append);
    }

    public synchronized List<MediaRecord> load(DataFormat format, String filePath) {
        if (!Files.exists(Path.of(filePath))) {
            return new ArrayList<>();
        }
        return storages.get(format).load(filePath);
    }

    public synchronized void reset(String filePath) {
        try {
            Files.deleteIfExists(Path.of(filePath));
        } catch (IOException e) {
            throw new StorageException("Не удалось очистить файл: " + e.getMessage(), e);
        }
    }

    private void createParentDirectory(String filePath) {
        Path parent = Path.of(filePath).getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new StorageException("Не удалось создать папку: " + e.getMessage(), e);
            }
        }
    }
}
