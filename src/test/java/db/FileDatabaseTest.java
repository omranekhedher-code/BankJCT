package db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileDatabaseTest {

    @Test
    void parseBalanceValueHandlesDotDecimal() {
        double v = FileDatabase.parseBalanceValue("1,234.56");
        assertEquals(1234.56, v, 0.0001);
    }

    @Test
    void parseBalanceValueHandlesCommaDecimal() {
        double v = FileDatabase.parseBalanceValue("1.234,56");
        assertEquals(1234.56, v, 0.0001);
    }

    @Test
    void parseBalanceValueRejectsInvalidFormat() {
        assertThrows(IllegalArgumentException.class, () -> FileDatabase.parseBalanceValue("12.34.56"));
        assertThrows(IllegalArgumentException.class, () -> FileDatabase.parseBalanceValue("abc123"));
    }

    @Test
    void parseBalanceValueSupportsNegativeAndZero() {
        assertEquals(0.0, FileDatabase.parseBalanceValue("0"), 0.0);
        assertEquals(-123.45, FileDatabase.parseBalanceValue("-123.45"), 0.0001);
    }
}

