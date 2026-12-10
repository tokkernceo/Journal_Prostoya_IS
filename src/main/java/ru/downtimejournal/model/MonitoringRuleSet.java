package ru.downtimejournal.model;

import java.util.Map;

public class MonitoringRuleSet {
    public String notificationMarkerPattern;
    public String hostPattern;
    public String hostLinkedGroup;
    public String hostPlainGroup;
    public String severityPattern;
    public String severityValueGroup;
    public String problemIdPattern;
    public String problemIdValueGroup;
    public String restoredAtPattern;
    public String restoredAtValueGroup;
    public String eventDatePattern;
    public String eventDateValueGroup;
    public String durationPattern;
    public Map<String, String> durationCaptureGroups;
    public Map<String, Long> durationUnitSeconds;
    public String ipAddressPattern;
    public String dateTimeFormat;
    public boolean ignoreIpHosts;
}
