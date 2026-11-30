package dataservice.decorator;

import dataservice.api.DataService;
import dataservice.sink.MetricSink;

import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

public final class MetricsDataServiceDecorator extends DataServiceDecorator {
    private final LongSupplier nanoTime;
    private final MetricSink metricSink;

    public MetricsDataServiceDecorator(DataService delegate, LongSupplier nanoTime, MetricSink metricSink) {
        super(delegate);
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
        this.metricSink = Objects.requireNonNull(metricSink, "metricSink");
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        long start = nanoTime.getAsLong();
        Throwable delegateFailure = null;
        try {
            return delegate.findDataByKey(key);
        } catch (RuntimeException | Error failure) {
            delegateFailure = failure;
            throw failure;
        } finally {
            recordMetric("find", start, delegateFailure);
        }
    }

    @Override
    public void saveData(String key, String data) {
        long start = nanoTime.getAsLong();
        Throwable delegateFailure = null;
        try {
            delegate.saveData(key, data);
        } catch (RuntimeException | Error failure) {
            delegateFailure = failure;
            throw failure;
        } finally {
            recordMetric("save", start, delegateFailure);
        }
    }

    @Override
    public boolean deleteData(String key) {
        long start = nanoTime.getAsLong();
        Throwable delegateFailure = null;
        try {
            return delegate.deleteData(key);
        } catch (RuntimeException | Error failure) {
            delegateFailure = failure;
            throw failure;
        } finally {
            recordMetric("delete", start, delegateFailure);
        }
    }

    private void recordMetric(String operation, long start, Throwable delegateFailure) {
        try {
            long elapsed = nanoTime.getAsLong() - start;
            metricSink.record(operation, elapsed);
        } catch (RuntimeException | Error failure) {
            if (delegateFailure == null) {
                throw failure;
            }
            if (delegateFailure != failure) {
                delegateFailure.addSuppressed(failure);
            }
        }
    }
}
