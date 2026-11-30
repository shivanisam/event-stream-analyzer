package com.eventstream;

import java.util.Map;

public interface RecordAggregator<R extends ParsedRecord> {
    Class<R> recordType();
    String outputName();
    void accept(R record);
    Map<String, Object> snapshot();
}
