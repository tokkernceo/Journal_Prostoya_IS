package ru.downtimejournal.service;

import ru.downtimejournal.model.DowntimeIncident;
import java.util.*;

public class TriggerFilterHandler extends MessageHandler {
    private final EventTypeService eventTypes;
    private final TriggerMatchingService matching;

    public TriggerFilterHandler(EventTypeService eventTypes, TriggerMatchingService matching) { this.eventTypes = eventTypes; this.matching = matching; }

    @Override protected void process(MessageContext context) {
        if (context.ignored) return;
        ParserStrategy.ParsedMessage m=context.message; Map<String,List<String>> t=context.triggers;
        List<String> hits = matching.matchingKeywords(m.text(), t.getOrDefault(TriggerKeys.INCIDENT, List.of()));
        MatchedTriggerRule groupHit = matching.selectRule(m.text(), t, key -> key.startsWith(TriggerKeys.GROUP_PREFIX)).orElse(null);
        if (hits.isEmpty() && groupHit == null) { context.ignored=true; return; }
        DowntimeIncident i = new DowntimeIncident(); i.startDateTime = m.dateTime(); i.sourceMessage = m.text(); i.matchedTriggers.addAll(hits);
        i.cause = m.text();
        if (groupHit != null) {
            context.matchedGroup = groupHit.key().substring(TriggerKeys.GROUP_PREFIX.length());
            i.objectGroup = context.matchedGroup;
            i.objectName = context.matchedGroup;
            i.matchedTriggers.addAll(groupHit.matchedKeywords());
        }
        i.matchedTriggers = i.matchedTriggers.stream().distinct().toList();
        i.incidentType = eventTypes.typeForKeywords(i.matchedTriggers);
        context.incident=i;
    }
}
