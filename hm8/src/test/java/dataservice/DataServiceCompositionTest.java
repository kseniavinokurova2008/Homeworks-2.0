package dataservice;

import dataservice.api.DataService;
import dataservice.event.DataEvent;
import dataservice.event.DataOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DataServiceCompositionTest {
    private final List<String> logs = new ArrayList<>();
    private final List<String> metrics = new ArrayList<>();
    private final List<DataEvent> events = new ArrayList<>();
    private long clock;
    private final DataServiceComposition composition = DataServiceComposition.create(
            logs::add, this::readClock, this::recordMetric);
    private final DataService service = composition.service();

    DataServiceCompositionTest() {
        composition.observable().addListener(events::add);
    }

    private long readClock() {
        clock += 10;
        return clock;
    }

    private void recordMetric(String operation, long nanos) {
        metrics.add(operation + "=" + nanos);
    }

    @Test
    void validSaveProducesOneLogMetricAndEvent() {
        service.saveData("key", "value");
        assertEquals(List.of("save key=key"), logs);
        assertEquals(List.of("save=10"), metrics);
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "key", Optional.of("value"))), events);
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
    }

    @Test
    void invalidSaveStopsBeforeAnySideEffects() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                service.saveData("key", " ");
            }
        });
        assertTrue(logs.isEmpty());
        assertTrue(metrics.isEmpty());
        assertTrue(events.isEmpty());
        assertEquals(0, clock);
        assertEquals(Optional.empty(), service.findDataByKey("key"));
    }

    @Test
    void deletePublishesEventAndInvalidatesCache() {
        service.saveData("key", "value");

        assertTrue(service.deleteData("key"));
        assertEquals(Optional.empty(), service.findDataByKey("key"));
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "key", Optional.of("value")),
                new DataEvent(DataOperation.DELETED, "key", Optional.empty())), events);
    }
}
