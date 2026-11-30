package com.eventstream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class ClassificationServiceTest {
    private final ClassificationService service = ClassificationService.defaults();
    private Optional<ParsedRecord> classify(String line) {
        return new KeyValueInputFormat().parse(line).flatMap(service::classify);
    }

    @Test void classifiesArbitrarySensorAndExponentReading() {
        assertEquals(new SensorReading("new_measurement", -125),
                classify("ts=now sensor=new_measurement reading=-1.25e2 extra=ignored").orElseThrow());
    }
    @Test void classifiesDeviceWithoutMessage() {
        assertEquals(new DeviceEvent(Severity.ERROR, "lock"),
                classify("ts=now severity=ERROR device=lock").orElseThrow());
    }
    @Test void classifiesAccessWithQuotedIdentifiers() {
        assertEquals(new AccessRecord("Ada L", "West Lobby", AccessRecord.Result.GRANTED, 12),
                classify("ts=now user=\"Ada L\" door=\"West Lobby\" result=GRANTED duration_ms=12").orElseThrow());
    }
    @ParameterizedTest
    @ValueSource(strings = {"ts=now sensor=x", "ts=now reading=2", "ts=now sensor=x reading=abc",
            "ts=now sensor=x reading=NaN", "ts=now sensor=x reading=Infinity", "ts=now sensor=x reading=1e999",
            "ts=now sensor=\"\" reading=2", "ts=now severity=DEBUG device=x", "ts=now severity=info device=x",
            "ts=now severity=INFO", "ts=now severity=INFO device=\"\"",
            "ts=now user=u door=d result=UNKNOWN duration_ms=2", "ts=now user=u door=d result=DENIED",
            "ts=now user=u door=d result=DENIED duration_ms=1.5",
            "ts=now user=u door=d result=DENIED duration_ms=2147483648",
            "ts=now user=\"\" door=d result=DENIED duration_ms=2", "ts=now unrelated=foo"})
    void skipsInvalidRecords(String line) { assertTrue(classify(line).isEmpty()); }

    @Test void firstValidClassifierWinsForAmbiguousFields() {
        assertInstanceOf(SensorReading.class,
                classify("ts=now sensor=x reading=2 severity=INFO device=d").orElseThrow());
        assertInstanceOf(DeviceEvent.class,
                classify("ts=now sensor=x reading=bad severity=INFO device=d").orElseThrow());
    }
    @Test void acceptsNewClassifierWithoutChangingService() {
        RecordClassifier custom = fields -> Optional.of(new DeviceEvent(Severity.WARN, "custom"));
        assertEquals(new DeviceEvent(Severity.WARN, "custom"),
                new ClassificationService(List.of(fields -> Optional.empty(), custom)).classify(Map.of()).orElseThrow());
    }
}
