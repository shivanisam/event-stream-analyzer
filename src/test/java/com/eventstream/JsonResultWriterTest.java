package com.eventstream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JsonResultWriterTest {
    @TempDir Path dir;
    @Test void writesTwoSpaceIndentationAndIntegerNumbersWithoutDecimalPoint() throws Exception {
        var stats = new LinkedHashMap<String, Object>();
        stats.put("count", 2); stats.put("average", new BigDecimal("45")); stats.put("std_dev", new BigDecimal("2.7"));
        new JsonResultWriter().write(dir.resolve("sensors.json"), Map.of("humidity", stats));
        assertEquals("{\n  \"humidity\": {\n    \"count\": 2,\n    \"average\": 45,\n    \"std_dev\": 2.7\n  }\n}\n",
                Files.readString(dir.resolve("sensors.json")));
    }
    @Test void escapesNamesAndArrayStringsIncludingControlCharacters() throws Exception {
        new JsonResultWriter().write(dir.resolve("out.json"), Map.of("a\"b\\c", List.of("x\ny\tz\r\b\f\u0001")));
        assertEquals("{\n  \"a\\\"b\\\\c\": [\n    \"x\\ny\\tz\\r\\b\\f\\u0001\"\n  ]\n}\n",
                Files.readString(dir.resolve("out.json")));
    }
    @Test void writesEmptyObjectAndArray() throws Exception {
        var writer = new JsonResultWriter();
        writer.write(dir.resolve("empty.json"), Map.of());
        assertEquals("{}\n", Files.readString(dir.resolve("empty.json")));
        writer.write(dir.resolve("array.json"), Map.of("users", List.of()));
        assertEquals("{\n  \"users\": []\n}\n", Files.readString(dir.resolve("array.json")));
    }
    @Test void avoidsScientificNotationForWholeNumbers() throws Exception {
        new JsonResultWriter().write(dir.resolve("out.json"), Map.of("max", new BigDecimal("1E+3")));
        assertTrue(Files.readString(dir.resolve("out.json")).contains(": 1000"));
    }
}
