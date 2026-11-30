package dataservice;

import dataservice.api.DataService;
import dataservice.cache.CachePolicies;
import dataservice.cache.CachePolicy;
import dataservice.cache.CachingDataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.function.Executable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CachingDataServiceDecoratorTest {
    private final ServiceDouble delegate = new ServiceDouble();
    private final DataService cached = new CachingDataServiceDecorator(delegate, CachePolicies.presentResultsOnly());

    @Test
    void secondSearchUsesCachedValueWithoutCallingDelegate() {
        delegate.storage.saveData("key", "value");
        assertEquals(Optional.of("value"), cached.findDataByKey("key"));
        assertEquals(1, delegate.finds);
        assertEquals(Optional.of("value"), cached.findDataByKey("key"));
        assertEquals(1, delegate.finds);
    }

    @ParameterizedTest
    @CsvSource({"true, 1", "false, 2"})
    void strategyControlsCachingOfMissingResults(boolean cacheMissing, int expectedFinds) {
        CachePolicy policy = cacheMissing ? CachePolicies.allResults() : CachePolicies.presentResultsOnly();
        DataService cache = new CachingDataServiceDecorator(delegate, policy);
        assertEquals(Optional.empty(), cache.findDataByKey("key"));
        assertEquals(Optional.empty(), cache.findDataByKey("key"));
        assertEquals(expectedFinds, delegate.finds);
    }

    @Test
    void successfulSaveReplacesCacheAndSuccessfulDeleteForcesNewSearch() {
        delegate.storage.saveData("key", "value1");
        assertEquals(Optional.of("value1"), cached.findDataByKey("key"));
        cached.saveData("key", "value2");
        assertEquals(Optional.of("value2"), cached.findDataByKey("key"));
        assertEquals(Optional.of("value2"), delegate.storage.findDataByKey("key"));
        assertEquals(1, delegate.finds);
        assertTrue(cached.deleteData("key"));
        assertEquals(Optional.empty(), cached.findDataByKey("key"));
        assertEquals(2, delegate.finds);
    }

    @Test
    void failedMutationsPropagateOriginalExceptionAndKeepCache() {
        cached.saveData("key", "value1");
        delegate.failure = new IllegalStateException("failure");

        assertSame(delegate.failure, assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                cached.saveData("key", "value2");
            }
        }));
        assertEquals(Optional.of("value1"), cached.findDataByKey("key"));
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                cached.deleteData("key");
            }
        }));
        assertEquals(Optional.of("value1"), cached.findDataByKey("key"));
        assertEquals(0, delegate.finds);
    }
}
