package dataservice;

import dataservice.api.DataService;
import dataservice.core.InMemoryDataService;
import dataservice.decorator.ValidationDataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.function.Executable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CoreAndValidationTest {
    private final ServiceDouble delegate = new ServiceDouble();
    private final DataService validated = new ValidationDataServiceDecorator(delegate);

    @Test
    void storageSavesReplacesAndDeletesValues() {
        DataService storage = new InMemoryDataService();
        assertEquals(Optional.empty(), storage.findDataByKey("key"));
        storage.saveData("key", "value1");
        assertEquals(Optional.of("value1"), storage.findDataByKey("key"));
        storage.saveData("key", "value2");
        assertEquals(Optional.of("value2"), storage.findDataByKey("key"));
        assertTrue(storage.deleteData("key"));
        assertEquals(Optional.empty(), storage.findDataByKey("key"));
        assertFalse(storage.deleteData("key"));
    }

    @Test
    void storageAndDecoratorConstructorRejectNull() {
        DataService storage = new InMemoryDataService();
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                storage.findDataByKey(null);
            }
        });
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                storage.saveData(null, "value");
            }
        });
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                storage.saveData("key", null);
            }
        });
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                storage.deleteData(null);
            }
        });
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                new ValidationDataServiceDecorator(null);
            }
        });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void invalidInputsNeverReachDelegate(String input) {
        Class<? extends RuntimeException> expected =
                input == null ? NullPointerException.class : IllegalArgumentException.class;
        assertThrows(expected, new Executable() {
            @Override
            public void execute() {
                validated.findDataByKey(input);
            }
        });
        assertThrows(expected, new Executable() {
            @Override
            public void execute() {
                validated.saveData(input, "value");
            }
        });
        assertThrows(expected, new Executable() {
            @Override
            public void execute() {
                validated.saveData("key", input);
            }
        });
        assertThrows(expected, new Executable() {
            @Override
            public void execute() {
                validated.deleteData(input);
            }
        });
        assertEquals(0, delegate.finds);
        assertEquals(0, delegate.writes);
    }

    @Test
    void acceptsOneThousandCharactersAndRejectsOneMore() {
        String permitted = "a".repeat(1000);
        validated.saveData("key", permitted);
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                validated.saveData("key", permitted + "a");
            }
        });
        assertEquals(Optional.of(permitted), delegate.storage.findDataByKey("key"));
        assertEquals(1, delegate.writes);
    }
}
