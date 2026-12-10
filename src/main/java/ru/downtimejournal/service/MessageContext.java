package ru.downtimejournal.service;

import ru.downtimejournal.model.DowntimeIncident;
import java.util.List;
import java.util.Map;

public class MessageContext {
    public final ParserStrategy.ParsedMessage message;
    public final Map<String, List<String>> triggers;
    public DowntimeIncident incident;
    public boolean ignored;
    public String matchedGroup;
    public MessageContext(ParserStrategy.ParsedMessage message, Map<String, List<String>> triggers) { this.message=message; this.triggers=triggers; }
}
