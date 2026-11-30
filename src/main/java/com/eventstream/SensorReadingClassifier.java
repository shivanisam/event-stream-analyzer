package com.eventstream;

import java.util.Map;
import java.util.Optional;

public final class SensorReadingClassifier implements RecordClassifier {
    @Override
    public Optional<ParsedRecord> classify(Map<String, String> fields) {
        if (!fields.containsKey("sensor") || !fields.containsKey("reading")) return Optional.empty();
        String sensor = fields.get("sensor");
        if (sensor.isBlank()) return Optional.empty();
        try {
            double reading = Double.parseDouble(fields.get("reading"));
            return Double.isFinite(reading) ? Optional.of(new SensorReading(sensor, reading)) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
