package com.eventstream;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class KeyValueInputFormat implements InputFormat {
    @Override
    public Optional<Map<String, String>> parse(String line) {
        Map<String, String> fields = new LinkedHashMap<>();
        int cursor = 0;
        int length = line.length();

        while (cursor < length) {
            while (cursor < length && Character.isWhitespace(line.charAt(cursor))) cursor++;
            if (cursor == length) break;

            int tokenStart = cursor;
            while (cursor < length && line.charAt(cursor) != '='
                    && !Character.isWhitespace(line.charAt(cursor))) cursor++;
            if (cursor == tokenStart || cursor == length || line.charAt(cursor) != '=') {
                return Optional.empty();
            }
            int equals = cursor++;

            String key = line.substring(tokenStart, equals);
            int valueStart = cursor;
            String value;
            if (cursor < length && line.charAt(cursor) == '"') {
                int closingQuote = line.indexOf('"', cursor + 1);
                if (closingQuote < 0) return Optional.empty();
                value = line.substring(cursor + 1, closingQuote);
                cursor = closingQuote + 1;
                if (cursor < length && !Character.isWhitespace(line.charAt(cursor))) return Optional.empty();
            } else {
                while (cursor < length && !Character.isWhitespace(line.charAt(cursor))) cursor++;
                value = line.substring(valueStart, cursor);
                if (value.isEmpty() || value.indexOf('"') >= 0) return Optional.empty();
            }
            if (fields.putIfAbsent(key, value) != null || key.isBlank()) return Optional.empty();
        }
        return fields.isEmpty() ? Optional.empty() : Optional.of(fields);
    }
}
