package com.eventstream;

import java.util.Map;
import java.util.Optional;

public interface RecordClassifier {
    Optional<ParsedRecord> classify(Map<String, String> fields);
}
