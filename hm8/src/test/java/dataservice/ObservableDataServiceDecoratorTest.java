package dataservice;

import dataservice.core.InMemoryDataService;
import dataservice.event.DataEvent;
import dataservice.event.DataOperation;
import dataservice.event.DataServiceListener;
import dataservice.event.ObservableDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ObservableDataServiceDecoratorTest {
    private final ObservableDataServiceDecorator observable =
            new ObservableDataServiceDecorator(new InMemoryDataService());

    @Test
    void subscriptionIsUniqueAndEventsDescribeOnlySuccessfulChanges() {
        List<DataEvent> events = new ArrayList<>();
        DataServiceListener listener = events::add;
        assertTrue(observable.addListener(listener));
        assertFalse(observable.addListener(listener));
        observable.saveData("key", "value");
        assertEquals(Optional.of("value"), observable.findDataByKey("key"));
        assertTrue(observable.deleteData("key"));
        assertFalse(observable.deleteData("key"));
        assertTrue(observable.removeListener(listener));
        assertFalse(observable.removeListener(listener));
        observable.saveData("key", "value");

        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "key", Optional.of("value")),
                new DataEvent(DataOperation.DELETED, "key", Optional.empty())), events);
    }

    @Test
    void subscriptionChangesDuringCallbackAffectOnlyNextEvent() {
        List<String> deliveries = new ArrayList<>();
        DataServiceListener second = new DataServiceListener() {
            @Override
            public void onDataChanged(DataEvent event) {
                deliveries.add("second:" + event.key());
            }
        };
        DataServiceListener added = new DataServiceListener() {
            @Override
            public void onDataChanged(DataEvent event) {
                deliveries.add("added:" + event.key());
            }
        };
        observable.addListener(new DataServiceListener() {
            @Override
            public void onDataChanged(DataEvent event) {
                deliveries.add("first:" + event.key());
                observable.removeListener(second);
                observable.addListener(added);
            }
        });
        observable.addListener(second);

        observable.saveData("key1", "value");
        observable.saveData("key2", "value");
        assertEquals(List.of("first:key1", "second:key1", "first:key2", "added:key2"), deliveries);
    }
}
