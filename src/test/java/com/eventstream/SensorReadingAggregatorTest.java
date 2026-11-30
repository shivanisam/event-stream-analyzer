package com.eventstream;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SensorReadingAggregatorTest {
    private final SensorReadingAggregator aggregator = new SensorReadingAggregator();
    @SuppressWarnings("unchecked")
    private Map<String, Object> stats(String sensor, double... values) {
        for (double value : values) aggregator.accept(new SensorReading(sensor, value));
        return (Map<String, Object>) aggregator.snapshot().get(sensor);
    }
    private void number(Map<String, Object> stats, String key, String expected) {
        assertEquals(0, new BigDecimal(expected).compareTo((BigDecimal) stats.get(key)), key);
    }
    @Test void calculatesEvenMedianMeanAndPopulationDeviation() {
        var result = stats("temperature", 21.5, 25, 18.5, 20);
        assertEquals(4, result.get("count"));
        number(result, "minimum", "18.5"); number(result, "median", "20.8");
        number(result, "average", "21.3"); number(result, "maximum", "25");
        number(result, "std_dev", "2.4");
    }
    @Test void calculatesOddMedianAfterSorting() {
        var result = stats("x", 9, 1, 3);
        number(result, "median", "3"); number(result, "average", "4.3");
    }
    @Test void singleReadingHasZeroDeviation() {
        var result = stats("x", -2.25);
        number(result, "minimum", "-2.3"); number(result, "maximum", "-2.3");
        number(result, "median", "-2.3"); number(result, "std_dev", "0");
    }
    @Test void groupsArbitraryNamesIndependently() {
        stats("custom", 40, 50); stats("other", 7);
        assertEquals(2, aggregator.snapshot().size());
        var result = stats("custom");
        number(result, "median", "45"); number(result, "std_dev", "5");
    }
    @Test void allEqualValuesHaveZeroDeviation() {
        number(stats("x", 5, 5, 5), "std_dev", "0");
    }
    @Test void handlesFiniteReadingsWhoseSumOrVarianceWouldOverflowDouble() {
        var result = stats("x", 1e308, -1e308);
        number(result, "average", "0"); number(result, "median", "0");
        number(result, "std_dev", "1e308");
    }
    @Test void snapshotsDoNotMutateValuesAndEmptyIsObject() {
        assertEquals(Map.of(), aggregator.snapshot());
        var first = stats("x", 4, 2);
        assertEquals(first, stats("x"));
        stats("x", 6);
        assertEquals(2, first.get("count"));
    }
}
