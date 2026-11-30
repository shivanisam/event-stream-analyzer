package com.eventstream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DeviceEventAggregatorTest {
    @SuppressWarnings("unchecked")
    private Map<String, Object> device(DeviceEventAggregator a, String name) {
        return (Map<String, Object>) ((Map<?, ?>) a.snapshot().get("by_device")).get(name);
    }
    @Test void emptyIsEmptyObject() { assertEquals(Map.of(), new DeviceEventAggregator().snapshot()); }
    @Test void aggregatesSeverityAndDevicesSeparately() {
        var a = new DeviceEventAggregator();
        a.accept(new DeviceEvent(Severity.INFO, "a")); a.accept(new DeviceEvent(Severity.INFO, "a"));
        a.accept(new DeviceEvent(Severity.ERROR, "a")); a.accept(new DeviceEvent(Severity.WARN, "b"));
        assertEquals(Map.of(Severity.CRITICAL, 0, Severity.ERROR, 1, Severity.WARN, 1, Severity.INFO, 2),
                a.snapshot().get("by_severity"));
        assertEquals(Map.of("total", 3, "most_frequent_severity", "INFO"), device(a, "a"));
        assertEquals(Map.of("total", 1, "most_frequent_severity", "WARN"), device(a, "b"));
    }
    @ParameterizedTest @EnumSource(Severity.class)
    void tiesChooseHighestSeverityAmongPresentLevels(Severity highest) {
        var a = new DeviceEventAggregator();
        for (Severity severity : Severity.values()) {
            if (severity.ordinal() >= highest.ordinal()) a.accept(new DeviceEvent(severity, "d"));
        }
        assertEquals(highest.name(), device(a, "d").get("most_frequent_severity"));
    }
}
