package com.eventstream;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AggregationServiceTest {
    private record NetworkLog(int bytes) implements ParsedRecord {}
    private static final class NetworkAggregator implements RecordAggregator<NetworkLog> {
        private int total;
        public Class<NetworkLog> recordType() { return NetworkLog.class; }
        public String outputName() { return "network"; }
        public void accept(NetworkLog record) { total += record.bytes(); }
        public Map<String, Object> snapshot() { return Map.of("bytes", total); }
    }
    @Test void dispatchesNewRecordTypeWithoutChangingCoreLogic() {
        var service = new AggregationService(List.of(new NetworkAggregator()));
        service.accept(new NetworkLog(12)); service.accept(new NetworkLog(8));
        assertEquals(Map.of("network", Map.of("bytes", 20)), service.snapshots());
    }
    @Test void defaultsIncludeThreeEmptyOutputs() {
        assertEquals(Map.of("sensors", Map.of(), "devices", Map.of(), "access", Map.of()),
                AggregationService.defaults().snapshots());
    }
    @Test void rejectsDuplicateRecordRegistrations() {
        assertThrows(IllegalArgumentException.class,
                () -> new AggregationService(List.of(new NetworkAggregator(), new NetworkAggregator())));
    }
    @Test void rejectsUnregisteredType() {
        assertThrows(IllegalArgumentException.class, () -> AggregationService.defaults().accept(new NetworkLog(1)));
    }
}
