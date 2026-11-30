package com.eventstream;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ClassificationService {
    private final List<RecordClassifier> classifiers;

    public ClassificationService(List<RecordClassifier> classifiers) {
        this.classifiers = List.copyOf(classifiers);
    }

    public Optional<ParsedRecord> classify(Map<String, String> fields) {
        return classifiers.stream()
                .map(classifier -> classifier.classify(fields))
                .flatMap(Optional::stream)
                .findFirst();
    }

    public static ClassificationService defaults() {
        return new ClassificationService(List.of(
                new SensorReadingClassifier(),
                new DeviceEventClassifier(),
                new AccessRecordClassifier()));
    }
}
