package ru.downtimejournal.storage;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonEventTypeStorage {
    private final Path file;
    public JsonEventTypeStorage(Path file) { this.file = file; }
    public List<String> load() {
        return JsonFiles.read(file, JsonFiles.listType(String.class), new ArrayList<>());
    }
    public void save(List<String> values) { JsonFiles.write(file, values); }
}
