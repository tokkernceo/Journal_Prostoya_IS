package ru.downtimejournal.storage;

import ru.downtimejournal.model.MonitoringRuleSet;
import java.nio.file.Path;

public class JsonMonitoringRulesStorage {
    private final Path file;
    public JsonMonitoringRulesStorage(Path file) { this.file = file; }
    public MonitoringRuleSet load() {
        MonitoringRuleSet rules = JsonFiles.read(file, MonitoringRuleSet.class, null);
        if (rules == null) throw new IllegalStateException("Не удалось прочитать правила мониторинга: " + file);
        return rules;
    }
}
