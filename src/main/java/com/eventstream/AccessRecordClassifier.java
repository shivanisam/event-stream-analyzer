package com.eventstream;

import java.util.Map;
import java.util.Optional;

public final class AccessRecordClassifier implements RecordClassifier {
    @Override
    public Optional<ParsedRecord> classify(Map<String, String> fields) {
        if (!fields.keySet().containsAll(java.util.Set.of("user", "door", "result", "duration_ms"))) {
            return Optional.empty();
        }
        if (fields.get("user").isBlank() || fields.get("door").isBlank()) return Optional.empty();
        try {
            AccessRecord.Result result = AccessRecord.Result.valueOf(fields.get("result"));
            int duration = Integer.parseInt(fields.get("duration_ms"));
            return Optional.of(new AccessRecord(fields.get("user"), fields.get("door"), result, duration));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
