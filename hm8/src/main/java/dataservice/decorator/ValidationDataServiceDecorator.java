package dataservice.decorator;

import dataservice.api.DataService;

import java.util.Objects;
import java.util.Optional;

public final class ValidationDataServiceDecorator extends DataServiceDecorator {
    private static final int MAX_DATA_LENGTH = 1000;

    public ValidationDataServiceDecorator(DataService delegate) {
        super(delegate);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        requireNonBlank(key, "key");
        return delegate.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        requireNonBlank(key, "key");
        requireNonBlank(data, "data");
        if (data.length() > MAX_DATA_LENGTH) {
            throw new IllegalArgumentException("data must not exceed " + MAX_DATA_LENGTH + " characters");
        }
        delegate.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        requireNonBlank(key, "key");
        return delegate.deleteData(key);
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
