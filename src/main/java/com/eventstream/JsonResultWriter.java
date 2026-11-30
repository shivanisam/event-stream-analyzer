package com.eventstream;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;

public final class JsonResultWriter implements ResultWriter {
    @Override
    public String extension() {
        return ".json";
    }

    @Override
    public void write(Path path, Map<String, Object> result) throws IOException {
        Files.writeString(path, Json.encode(result) + System.lineSeparator(), StandardCharsets.UTF_8);
    }

    private static final class Json {
        static String encode(Object value) {
            StringBuilder output = new StringBuilder();
            append(value, output, 0);
            return output.toString();
        }

        private static void append(Object value, StringBuilder output, int depth) {
            if (value instanceof Map<?, ?> map) {
                appendMap(map, output, depth);
            } else if (value instanceof Iterable<?> values) {
                appendArray(values, output, depth);
            } else if (value instanceof String text) {
                appendString(text, output);
            } else if (value instanceof java.math.BigDecimal decimal) {
                output.append(decimal.toPlainString());
            } else if (value instanceof Number || value instanceof Boolean) {
                output.append(value);
            } else if (value == null) {
                output.append("null");
            } else {
                throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass().getName());
            }
        }

        private static void appendMap(Map<?, ?> map, StringBuilder output, int depth) {
            if (map.isEmpty()) {
                output.append("{}");
                return;
            }
            output.append("{\n");
            Iterator<? extends Map.Entry<?, ?>> entries = map.entrySet().iterator();
            while (entries.hasNext()) {
                Map.Entry<?, ?> entry = entries.next();
                indent(output, depth + 1);
                appendString(String.valueOf(entry.getKey()), output);
                output.append(": ");
                append(entry.getValue(), output, depth + 1);
                output.append(entries.hasNext() ? ",\n" : "\n");
            }
            indent(output, depth);
            output.append('}');
        }

        private static void appendArray(Iterable<?> values, StringBuilder output, int depth) {
            Iterator<?> iterator = values.iterator();
            if (!iterator.hasNext()) {
                output.append("[]");
                return;
            }
            output.append("[\n");
            while (iterator.hasNext()) {
                indent(output, depth + 1);
                append(iterator.next(), output, depth + 1);
                output.append(iterator.hasNext() ? ",\n" : "\n");
            }
            indent(output, depth);
            output.append(']');
        }

        private static void appendString(String value, StringBuilder output) {
            output.append('"');
            for (int index = 0; index < value.length(); index++) {
                char character = value.charAt(index);
                switch (character) {
                    case '"' -> output.append("\\\"");
                    case '\\' -> output.append("\\\\");
                    case '\b' -> output.append("\\b");
                    case '\f' -> output.append("\\f");
                    case '\n' -> output.append("\\n");
                    case '\r' -> output.append("\\r");
                    case '\t' -> output.append("\\t");
                    default -> {
                        if (character < 0x20) output.append(String.format("\\u%04x", (int) character));
                        else output.append(character);
                    }
                }
            }
            output.append('"');
        }

        private static void indent(StringBuilder output, int depth) {
            output.append("  ".repeat(depth));
        }
    }
}
