package dataservice;

import dataservice.api.DataService;
import dataservice.decorator.LoggingDataServiceDecorator;
import dataservice.decorator.MetricsDataServiceDecorator;
import dataservice.sink.MetricSink;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LoggingAndMetricsTest {
    private final ServiceDouble delegate = new ServiceDouble();
    private final long[] times = {10, 17, 20, 30, 40, 55};
    private int reads;

    @Test
    void logsExactMessagesUsingActualOperationResults() {
        List<String> messages = new ArrayList<>();
        DataService logging = new LoggingDataServiceDecorator(delegate, messages::add);
        logging.saveData("key", "value");
        assertEquals(Optional.of("value"), logging.findDataByKey("key"));
        assertTrue(logging.deleteData("key"));
        assertEquals(List.of("save key=key", "find key=key found=true", "delete key=key deleted=true"), messages);
    }

    @Test
    void delegateFailuresPropagateWithoutLogging() {
        List<String> messages = new ArrayList<>();
        DataService logging = new LoggingDataServiceDecorator(delegate, messages::add);
        delegate.failure = new IllegalStateException("failure");

        assertSame(delegate.failure, assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                logging.findDataByKey("key");
            }
        }));
        assertTrue(messages.isEmpty());
    }

    @Test
    void metricsRecordOperationAndElapsedTimeForSuccessAndFailure() {
        List<String> metrics = new ArrayList<>();
        MetricSink sink = new MetricSink() {
            @Override
            public void record(String operation, long nanos) {
                metrics.add(operation + "=" + nanos);
            }
        };
        DataService measured = new MetricsDataServiceDecorator(delegate, this::readClock, sink);

        measured.saveData("key", "value");
        assertEquals(Optional.of("value"), measured.findDataByKey("key"));
        delegate.failure = new IllegalStateException("failure");
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                measured.deleteData("key");
            }
        }));

        assertEquals(6, reads);
        assertEquals(List.of("save=7", "find=10", "delete=15"), metrics);
    }

    private long readClock() {
        long time = times[reads];
        reads++;
        return time;
    }
}
