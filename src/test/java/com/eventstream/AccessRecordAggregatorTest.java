package com.eventstream;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AccessRecordAggregatorTest {
    private final AccessRecordAggregator aggregator = new AccessRecordAggregator();
    private void add(String user, String door, AccessRecord.Result result, int duration) {
        aggregator.accept(new AccessRecord(user, door, result, duration));
    }
    @SuppressWarnings("unchecked") private Map<String, Object> door(String name) {
        return (Map<String, Object>) aggregator.snapshot().get(name);
    }
    @Test void nearestRankForEvenListDiffersFromMedian() {
        for (int n : new int[]{60, 12, 45, 20}) add("u", "d", AccessRecord.Result.GRANTED, n);
        assertEquals(Map.of("min", 12, "50_percentile", 20, "90_percentile", 60,
                "99_percentile", 60, "max", 60), door("d").get("decision_times"));
        assertEquals(Map.of("GRANTED", 4, "DENIED", 0), door("d").get("results"));
    }
    @Test void nearestRankAtExactPercentileBoundaries() {
        for (int n = 100; n >= 1; n--) add("u", "d", AccessRecord.Result.GRANTED, n);
        assertEquals(Map.of("min", 1, "50_percentile", 50, "90_percentile", 90,
                "99_percentile", 99, "max", 100), door("d").get("decision_times"));
    }
    @Test void flagsAtThreeDeniedAttemptsPerDoorAndSortsUsers() {
        for (String user : List.of("z", "a")) {
            for (int i = 0; i < 3; i++) add(user, "d", AccessRecord.Result.DENIED, 1);
        }
        add("other", "d", AccessRecord.Result.DENIED, 2);
        add("other", "d", AccessRecord.Result.DENIED, 2);
        add("other", "d", AccessRecord.Result.GRANTED, 2);
        add("other", "second", AccessRecord.Result.DENIED, 2);
        assertEquals(List.of("a", "z"), door("d").get("flagged_users"));
        assertEquals(List.of(), door("second").get("flagged_users"));
        assertEquals(Map.of("GRANTED", 1, "DENIED", 8), door("d").get("results"));
    }
    @Test void singleRecordHasIdenticalPercentilesAndZeroAbsentResult() {
        add("u", "d", AccessRecord.Result.DENIED, 12);
        assertEquals(Map.of("min", 12, "50_percentile", 12, "90_percentile", 12,
                "99_percentile", 12, "max", 12), door("d").get("decision_times"));
        assertEquals(Map.of("GRANTED", 0, "DENIED", 1), door("d").get("results"));
    }
    @Test void emptyIsEmptyObject() { assertEquals(Map.of(), aggregator.snapshot()); }
}
