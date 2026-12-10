package ru.downtimejournal.storage;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class JsonLegacyTriggerTypeStorage {
    private final Path file;
    public JsonLegacyTriggerTypeStorage(Path file) { this.file = file; }
    public Map<String,String> load() {
        return JsonFiles.read(file, new com.google.gson.reflect.TypeToken<Map<String,String>>(){}.getType(), new LinkedHashMap<>());
    }
}
