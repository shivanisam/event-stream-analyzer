package com.eventstream;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SensorReadingAggregator implements RecordAggregator<SensorReading> {
    private final Map<String, List<Double>> readings = new LinkedHashMap<>();

    @Override
    public Class<SensorReading> recordType() {
        return SensorReading.class;
    }

    @Override
    public String outputName() {
        return "sensors";
    }

    @Override
    public void accept(SensorReading record) {
        readings.computeIfAbsent(record.sensor(), ignored -> new ArrayList<>()).add(record.reading());
    }

    @Override
    public Map<String, Object> snapshot() {
        Map<String, Object> result = new LinkedHashMap<>();
        readings.forEach((sensor, values) -> result.put(sensor, summarize(values)));
        return result;
    }

    private Map<String, Object> summarize(List<Double> values) {
        List<Double> sorted = values.stream().sorted().toList();
        // Decimal arithmetic avoids overflow for large, but finite, input readings.
        List<BigDecimal> decimals = sorted.stream().map(BigDecimal::valueOf).toList();
        BigDecimal count = BigDecimal.valueOf(values.size());
        BigDecimal mean = decimals.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(count, MathContext.DECIMAL128);
        BigDecimal variance = decimals.stream().map(value -> value.subtract(mean).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add).divide(count, MathContext.DECIMAL128);
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("count", values.size());
        stats.put("minimum", rounded(decimals.get(0)));
        int middle = sorted.size() / 2;
        BigDecimal median = sorted.size() % 2 == 0
                ? decimals.get(middle - 1).add(decimals.get(middle)).divide(BigDecimal.valueOf(2))
                : decimals.get(middle);
        stats.put("median", rounded(median));
        stats.put("average", rounded(mean));
        stats.put("maximum", rounded(decimals.get(decimals.size() - 1)));
        stats.put("std_dev", rounded(variance.sqrt(MathContext.DECIMAL128)));
        return stats;
    }

    private static BigDecimal rounded(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
    }
}
