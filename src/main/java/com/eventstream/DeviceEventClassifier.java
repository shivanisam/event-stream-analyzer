package com.eventstream;

import java.util.Map;
import java.util.Optional;

public final class DeviceEventClassifier implements RecordClassifier {
    @Override
    public Optional<ParsedRecord> classify(Map<String, String> fields) {
        if (!fields.containsKey("severity") || !fields.containsKey("device")) return Optional.empty();
        String device = fields.get("device");
        if (device.isBlank()) return Optional.empty();
        try {
            return Optional.of(new DeviceEvent(Severity.valueOf(fields.get("severity")), device));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
