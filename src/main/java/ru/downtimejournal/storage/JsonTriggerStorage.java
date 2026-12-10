package ru.downtimejournal.storage;

import java.nio.file.Path;
import java.util.*;

public class JsonTriggerStorage {
    private final Path file;
    public JsonTriggerStorage(Path file) { this.file = file; }
    public Map<String, List<String>> load() {
        Map<String, List<String>> fallback = new LinkedHashMap<>();
        for (String key : List.of("incident", "defaultGroup")) fallback.put(key, new ArrayList<>());
        Map<String, List<String>> loaded = JsonFiles.read(file, new com.google.gson.reflect.TypeToken<Map<String, List<String>>>(){}.getType(), fallback);
        fallback.forEach((key, value) -> loaded.putIfAbsent(key, value));
        return loaded;
    }
    public void save(Map<String, List<String>> triggers) { JsonFiles.write(file, triggers); }
}
