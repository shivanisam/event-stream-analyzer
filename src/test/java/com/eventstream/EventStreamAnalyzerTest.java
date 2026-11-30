package com.eventstream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EventStreamAnalyzerTest {
    @TempDir Path dir;
    private Path input(String content) throws Exception {
        return Files.writeString(dir.resolve("events.txt"), content);
    }
    @Test void mixedInputProducesAllFilesAndSkipsBadLinesSilently() throws Exception {
        Path in = input("""
                ts=now sensor=temperature reading=21.5
                ts=now severity=ERROR device=lock msg="Latch jammed"
                ts=now user="Ada L" door="West Lobby" result=DENIED duration_ms=30
                ts=now ###CORRUPTED LINE### !!!
                ts=now sensor=temperature reading=abc
                ts=now severity=UNKNOWN device=lock
                """);
        Path out = dir.resolve("nested/results");
        PrintStream original = System.err;
        var errors = new ByteArrayOutputStream();
        try {
            System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
            assertEquals(0, EventStreamAnalyzer.run(new String[]{"--file", in.toString(), "--outdir", out.toString()}));
        } finally { System.setErr(original); }
        assertEquals("", errors.toString(StandardCharsets.UTF_8));
        assertTrue(Files.readString(out.resolve("sensors.json")).contains("\"count\": 1"));
        assertTrue(Files.readString(out.resolve("devices.json")).contains("\"most_frequent_severity\": \"ERROR\""));
        assertTrue(Files.readString(out.resolve("access.json")).contains("\"West Lobby\""));
        try (var files = Files.list(out)) { assertEquals(3, files.count()); }
    }
    @ParameterizedTest @ValueSource(strings = {"", "garbage\nts=now reading=bad\n"})
    void emptyOrAllInvalidInputWritesThreeEmptyObjects(String content) throws Exception {
        Path in = input(content), out = dir.resolve("results");
        assertEquals(0, EventStreamAnalyzer.run(new String[]{"--outdir", out.toString(), "--file", in.toString()}));
        for (String name : List.of("sensors", "devices", "access")) {
            assertEquals("{}\n", Files.readString(out.resolve(name + ".json")));
        }
    }
    @Test void missingFileArgumentExplainsError() { error(new String[]{}, "--file"); }
    @Test void nonexistentInputExplainsError() { error(new String[]{"--file", dir.resolve("absent").toString()}, "does not exist"); }
    @Test void directoryIsNotAnInputFile() { error(new String[]{"--file", dir.toString()}, "Input file"); }
    @Test void missingFlagValueExplainsError() { error(new String[]{"--file"}, "Missing value"); }
    @Test void anotherFlagIsNotAValue() { error(new String[]{"--file", "--outdir", "results"}, "Missing value"); }
    @Test void unknownArgumentIsRejected() { error(new String[]{"--wat"}, "Unknown argument"); }
    @Test void repeatedFileIsRejected() throws Exception {
        String in = input("").toString();
        error(new String[]{"--file", in, "--file", in}, "only once");
    }
    @Test void repeatedOutputDirectoryIsRejectedEvenWhenFirstIsDot() throws Exception {
        error(new String[]{"--file", input("").toString(), "--outdir", ".", "--outdir", dir.toString()}, "only once");
    }
    @Test void unwritableOutputPathReportsError() throws Exception {
        Path in = input("");
        Path out = Files.writeString(dir.resolve("not-directory"), "x");
        error(new String[]{"--file", in.toString(), "--outdir", out.toString()}, "Error:");
    }
    private void error(String[] args, String expected) {
        PrintStream original = System.err;
        var errors = new ByteArrayOutputStream();
        try {
            System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
            assertNotEquals(0, EventStreamAnalyzer.run(args));
        } finally { System.setErr(original); }
        assertTrue(errors.toString(StandardCharsets.UTF_8).contains(expected), errors.toString());
    }
}
