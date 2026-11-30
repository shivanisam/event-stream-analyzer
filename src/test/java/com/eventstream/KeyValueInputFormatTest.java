package com.eventstream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class KeyValueInputFormatTest {
    private final InputFormat parser = new KeyValueInputFormat();

    @Test void parsesQuotedSpacesAndExtraFields() {
        var fields = parser.parse("ts=now severity=INFO device=thermostat msg=\"Heartbeat OK\" code=E41").orElseThrow();
        assertEquals("Heartbeat OK", fields.get("msg"));
        assertEquals("E41", fields.get("code"));
        assertEquals(5, fields.size());
    }

    @Test void parsesMultipleQuotedValuesAndEqualsInsideValues() {
        var fields = parser.parse("ts=now user=\"Ada Lovelace\" door=\"West Lobby\" msg=\"a=b c\" token=x=y").orElseThrow();
        assertEquals("Ada Lovelace", fields.get("user"));
        assertEquals("West Lobby", fields.get("door"));
        assertEquals("a=b c", fields.get("msg"));
        assertEquals("x=y", fields.get("token"));
    }

    @Test void acceptsWhitespaceUnicodeAndEmptyQuotedExtraValue() {
        var fields = parser.parse("  ts=now\t sensor=温度 reading=-2.5 note=\"\"  ").orElseThrow();
        assertEquals("温度", fields.get("sensor"));
        assertEquals("", fields.get("note"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "###CORRUPTED LINE### !!!", "ts=now sensor",
            "ts=now =bad", "ts=now x=", "ts=now x=\"unclosed value", "ts=now x=\"ok\"junk",
            "ts=now x=ab\"cd", "ts=now x=1 x=2", "ts=now x=\"a\"\"b\""})
    void rejectsMalformedLines(String line) {
        assertTrue(parser.parse(line).isEmpty());
    }
}
