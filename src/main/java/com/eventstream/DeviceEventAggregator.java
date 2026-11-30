package com.eventstream;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DeviceEventAggregator implements RecordAggregator<DeviceEvent> {
    private final EnumMap<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
    private final Map<String, EnumMap<Severity, Integer>> byDevice = new LinkedHashMap<>();

    public DeviceEventAggregator() {
        for (Severity severity : Severity.values()) bySeverity.put(severity, 0);
    }

    @Override
    public Class<DeviceEvent> recordType() {
        return DeviceEvent.class;
    }

    @Override
    public String outputName() {
        return "devices";
    }

    @Override
    public void accept(DeviceEvent record) {
        bySeverity.merge(record.severity(), 1, Integer::sum);
        byDevice.computeIfAbsent(record.device(), ignored -> new EnumMap<>(Severity.class))
                .merge(record.severity(), 1, Integer::sum);
    }

    @Override
    public Map<String, Object> snapshot() {
        if (byDevice.isEmpty()) return new LinkedHashMap<>();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("by_severity", new LinkedHashMap<>(bySeverity));
        Map<String, Object> devices = new LinkedHashMap<>();
        byDevice.forEach((device, counts) -> {
            Severity mostFrequent = java.util.Arrays.stream(Severity.values())
                    .max(java.util.Comparator.comparingInt((Severity severity) -> counts.getOrDefault(severity, 0))
                            .thenComparingInt(severity -> -severity.ordinal()))
                    .orElseThrow();
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("total", counts.values().stream().mapToInt(Integer::intValue).sum());
            stats.put("most_frequent_severity", mostFrequent.name());
            devices.put(device, stats);
        });
        result.put("by_device", devices);
        return result;
    }
}
