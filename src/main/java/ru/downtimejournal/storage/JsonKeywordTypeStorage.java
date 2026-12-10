package ru.downtimejournal.storage;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class JsonKeywordTypeStorage {
    private final Path file;
    public JsonKeywordTypeStorage(Path file) { this.file = file; }
    public Map<String, String> load() {
        return JsonFiles.read(file, new com.google.gson.reflect.TypeToken<Map<String, String>>(){}.getType(), new LinkedHashMap<>());
    }
    public void save(Map<String, String> values) { JsonFiles.write(file, values); }
}
