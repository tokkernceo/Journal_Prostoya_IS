package ru.downtimejournal.storage;

import ru.downtimejournal.model.IncidentStatusSettings;
import java.nio.file.Path;

public class JsonIncidentStatusStorage {
    private final Path file;
    public JsonIncidentStatusStorage(Path file) { this.file = file; }
    public IncidentStatusSettings load() { return JsonFiles.read(file, IncidentStatusSettings.class, new IncidentStatusSettings()); }
    public void save(IncidentStatusSettings settings) { JsonFiles.write(file, settings); }
}
