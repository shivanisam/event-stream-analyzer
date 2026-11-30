package com.eventstream;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AggregationService {
    private final Map<Class<?>, RecordAggregator<?>> aggregators = new LinkedHashMap<>();

    public AggregationService(List<RecordAggregator<?>> configuredAggregators) {
        java.util.Set<String> outputNames = new java.util.HashSet<>();
        configuredAggregators.forEach(aggregator -> {
            if (!aggregator.outputName().matches("[A-Za-z0-9_-]+") || !outputNames.add(aggregator.outputName())) {
                throw new IllegalArgumentException("Invalid or duplicate output name: " + aggregator.outputName());
            }
            if (aggregators.putIfAbsent(aggregator.recordType(), aggregator) != null) {
                throw new IllegalArgumentException("Duplicate aggregator for " + aggregator.recordType().getName());
            }
        });
    }

    public void accept(ParsedRecord record) {
        RecordAggregator<?> aggregator = aggregators.get(record.getClass());
        if (aggregator == null) throw new IllegalArgumentException("No aggregator for " + record.getClass().getName());
        acceptTyped(aggregator, record);
    }

    private <R extends ParsedRecord> void acceptTyped(RecordAggregator<R> aggregator, ParsedRecord record) {
        aggregator.accept(aggregator.recordType().cast(record));
    }

    public Map<String, Map<String, Object>> snapshots() {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        aggregators.forEach((type, aggregator) -> result.put(aggregator.outputName(), aggregator.snapshot()));
        return result;
    }

    public static AggregationService defaults() {
        return new AggregationService(List.of(
                new SensorReadingAggregator(),
                new DeviceEventAggregator(),
                new AccessRecordAggregator()));
    }
}
