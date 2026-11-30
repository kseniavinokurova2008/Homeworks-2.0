package dataservice;

import dataservice.api.DataService;
import dataservice.cache.CachePolicies;
import dataservice.cache.CachingDataServiceDecorator;
import dataservice.core.InMemoryDataService;
import dataservice.decorator.LoggingDataServiceDecorator;
import dataservice.decorator.MetricsDataServiceDecorator;
import dataservice.decorator.ValidationDataServiceDecorator;
import dataservice.event.ObservableDataServiceDecorator;
import dataservice.sink.LogSink;
import dataservice.sink.MetricSink;

import java.util.Objects;
import java.util.function.LongSupplier;

public record DataServiceComposition(DataService service, ObservableDataServiceDecorator observable) {
    public DataServiceComposition {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(observable, "observable");
    }

    public static DataServiceComposition create(LogSink logSink, LongSupplier nanoTime, MetricSink metricSink) {
        DataService storage = new InMemoryDataService();
        DataService cached = new CachingDataServiceDecorator(storage, CachePolicies.presentResultsOnly());
        ObservableDataServiceDecorator observable = new ObservableDataServiceDecorator(cached);
        DataService service = new ValidationDataServiceDecorator(
                new LoggingDataServiceDecorator(
                        new MetricsDataServiceDecorator(observable, nanoTime, metricSink), logSink));
        return new DataServiceComposition(service, observable);
    }
}
