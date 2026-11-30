package com.eventstream;

public record SensorReading(String sensor, double reading) implements ParsedRecord {
}
