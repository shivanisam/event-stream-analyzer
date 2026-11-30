package com.eventstream;

public record AccessRecord(String user, String door, Result result, int durationMs) implements ParsedRecord {
    public enum Result { GRANTED, DENIED }
}
