package com.eventstream;

public record DeviceEvent(Severity severity, String device) implements ParsedRecord {
}
