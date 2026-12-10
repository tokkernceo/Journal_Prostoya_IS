package ru.downtimejournal.storage;

import ru.downtimejournal.model.MessengerParserRuleSet;
import java.nio.file.Path;

public class JsonMessengerParserRuleStorage {
    private final Path file;
    public JsonMessengerParserRuleStorage(Path file) { this.file = file; }
    public MessengerParserRuleSet load() {
        MessengerParserRuleSet rules = JsonFiles.read(file, MessengerParserRuleSet.class, null);
        if (rules == null || rules.headers == null || rules.headers.isEmpty())
            throw new IllegalStateException("Не удалось прочитать правила разбора чата: " + file);
        return rules;
    }
}
