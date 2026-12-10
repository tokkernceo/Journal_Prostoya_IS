package ru.downtimejournal.model;

public class IncidentStatusDefinition {
    public String id;
    public String label;

    public IncidentStatusDefinition() { }
    public IncidentStatusDefinition(String id, String label) { this.id = id; this.label = label; }
    @Override public String toString() { return label; }
}
