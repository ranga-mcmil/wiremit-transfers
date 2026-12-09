package com.wiremit.transfers.transfer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @ParameterizedTest(name = "USD {0} -> {1} cents")
    @CsvSource({
            "66.67,   6667",
            "10,      1000",
            "10.5,    1050",
            "1000.00, 100000"
    })
    void convertsUsdToCents(String usd, long expectedCents) {
        assertEquals(expectedCents, Money.toCents(new BigDecimal(usd)));
    }

    @Test
    void rejectsMoreThanTwoDecimals() {
        assertThrows(ArithmeticException.class, () -> Money.toCents(new BigDecimal("66.675")));
    }

    @Test
    void convertsCentsToUsdKeepingTwoDecimals() {
        assertEquals(new BigDecimal("66.67"), Money.toUsd(6667));
        assertEquals("2.00", Money.toUsd(200).toString());
    }
}