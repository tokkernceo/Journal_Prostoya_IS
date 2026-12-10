package ru.downtimejournal.model;

import java.util.ArrayList;
import java.util.List;

public class IncidentStatusSettings {
    public String defaultStatusId;
    public String closedStatusId;
    public List<IncidentStatusDefinition> statuses = new ArrayList<>();
}
