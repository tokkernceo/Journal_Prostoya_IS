package ru.downtimejournal.service;

import java.util.*;

public class ComponentClassifierHandler extends MessageHandler {
    private final TriggerMatchingService matching;

    public ComponentClassifierHandler(TriggerMatchingService matching) { this.matching = matching; }

    @Override protected void process(MessageContext context) {
        if (context.ignored || context.incident==null) return;
        if (context.matchedGroup == null) {
            String group=classify(context.message.text(),context.triggers,matching);
            context.incident.objectGroup=group;
            context.incident.objectName=group;
        }
    }
    public static String classify(String text, Map<String, List<String>> t, TriggerMatchingService matching) {
        return matching.selectRule(text, t, key -> key.startsWith(TriggerKeys.CLASSIFIER_PREFIX))
                .map(rule -> rule.key().substring(TriggerKeys.CLASSIFIER_PREFIX.length()))
                .orElseGet(() -> t.getOrDefault(TriggerKeys.DEFAULT_GROUP,List.of()).stream().findFirst().orElse(""));
    }
}
