package ru.downtimejournal.storage;

import java.nio.file.Path;
import java.util.*;

public class JsonObjectGroupStorage {
    private final Path file;
    public JsonObjectGroupStorage(Path file) { this.file = file; }
    public List<String> load() {
        return JsonFiles.read(file, JsonFiles.listType(String.class), new ArrayList<>());
    }
    public void save(List<String> groups) { JsonFiles.write(file, groups); }
}
