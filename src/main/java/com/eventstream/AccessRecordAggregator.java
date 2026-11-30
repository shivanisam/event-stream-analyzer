package com.eventstream;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class AccessRecordAggregator implements RecordAggregator<AccessRecord> {
    private static final int FLAGGED_ATTEMPT_THRESHOLD = 3;
    private final Map<String, DoorStats> doors = new LinkedHashMap<>();

    @Override
    public Class<AccessRecord> recordType() {
        return AccessRecord.class;
    }

    @Override
    public String outputName() {
        return "access";
    }

    @Override
    public void accept(AccessRecord record) {
        doors.computeIfAbsent(record.door(), ignored -> new DoorStats()).add(record);
    }

    @Override
    public Map<String, Object> snapshot() {
        Map<String, Object> result = new LinkedHashMap<>();
        doors.forEach((door, stats) -> result.put(door, stats.snapshot()));
        return result;
    }

    private static final class DoorStats {
        private final List<Integer> durations = new ArrayList<>();
        private final EnumMap<AccessRecord.Result, Integer> results = new EnumMap<>(AccessRecord.Result.class);
        private final Map<String, Integer> deniedByUser = new TreeMap<>();

        void add(AccessRecord record) {
            durations.add(record.durationMs());
            results.merge(record.result(), 1, Integer::sum);
            if (record.result() == AccessRecord.Result.DENIED) {
                deniedByUser.merge(record.user(), 1, Integer::sum);
            }
        }

        Map<String, Object> snapshot() {
            List<Integer> sorted = durations.stream().sorted().toList();
            Map<String, Object> decisionTimes = new LinkedHashMap<>();
            decisionTimes.put("min", sorted.get(0));
            decisionTimes.put("50_percentile", percentile(sorted, 50));
            decisionTimes.put("90_percentile", percentile(sorted, 90));
            decisionTimes.put("99_percentile", percentile(sorted, 99));
            decisionTimes.put("max", sorted.get(sorted.size() - 1));

            Map<String, Object> resultCounts = new LinkedHashMap<>();
            resultCounts.put("GRANTED", results.getOrDefault(AccessRecord.Result.GRANTED, 0));
            resultCounts.put("DENIED", results.getOrDefault(AccessRecord.Result.DENIED, 0));

            Map<String, Object> door = new LinkedHashMap<>();
            door.put("decision_times", decisionTimes);
            door.put("results", resultCounts);
            door.put("flagged_users", deniedByUser.entrySet().stream()
                    .filter(entry -> entry.getValue() >= FLAGGED_ATTEMPT_THRESHOLD)
                    .map(Map.Entry::getKey)
                    .sorted(Comparator.naturalOrder())
                    .toList());
            return door;
        }

        private int percentile(List<Integer> sorted, int percentile) {
            int index = (int) (((long) percentile * sorted.size() + 99) / 100) - 1;
            return sorted.get(index);
        }
    }
}
