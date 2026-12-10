package ru.downtimejournal.storage;

import ru.downtimejournal.model.TriggerMatchingSettings;
import java.nio.file.Path;

public class JsonTriggerMatchingSettingsStorage {
    private final Path file;
    public JsonTriggerMatchingSettingsStorage(Path file) { this.file = file; }
    public TriggerMatchingSettings load() { return JsonFiles.read(file, TriggerMatchingSettings.class, new TriggerMatchingSettings()); }
}
