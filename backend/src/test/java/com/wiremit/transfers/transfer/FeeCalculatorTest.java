package com.wiremit.transfers.transfer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeCalculatorTest {

    @DisplayName("matches the examples from the brief")
    @ParameterizedTest(name = "{0} cents -> fee {1} cents")
    @CsvSource({
            "1000,   200",    // USD 10.00   -> 3% is 0.30, minimum applies -> 2.00
            "5000,   200",    // USD 50.00   -> 3% is 1.50, minimum applies -> 2.00
            "6667,   200",    // USD 66.67   -> 3% is 2.0001, rounds to 2.00
            "10000,  300",    // USD 100.00  -> 3.00
            "100000, 3000"    // USD 1000.00 -> 30.00
    })
    void matchesBriefExamples(long amountCents, long expectedFeeCents) {
        assertEquals(expectedFeeCents, FeeCalculator.calculateFeeCents(amountCents));
    }

    @DisplayName("switches from the minimum fee to 3% at the right amount")
    @ParameterizedTest(name = "{0} cents -> fee {1} cents")
    @CsvSource({
            "6683, 200",      // 3% is 200.49 -> rounds down to 200 (same as the minimum)
            "6684, 201"       // 3% is 200.52 -> rounds up to 201 (first amount above the minimum)
    })
    void switchesFromMinimumToPercentage(long amountCents, long expectedFeeCents) {
        assertEquals(expectedFeeCents, FeeCalculator.calculateFeeCents(amountCents));
    }

    @DisplayName("rounds half-up, not banker's rounding")
    @ParameterizedTest(name = "{0} cents -> fee {1} cents")
    @CsvSource({
            "10150, 305",     // 3% is exactly 304.5 -> half-up gives 305 (banker's would give 304)
            "10250, 308"      // 3% is exactly 307.5 -> 308
    })
    void roundsHalfUp(long amountCents, long expectedFeeCents) {
        assertEquals(expectedFeeCents, FeeCalculator.calculateFeeCents(amountCents));
    }

    @DisplayName("keeps the cents instead of rounding to whole dollars")
    @ParameterizedTest(name = "{0} cents -> fee {1} cents")
    @CsvSource({
            "15050, 452"      // USD 150.50 -> 4.515 -> 4.52 (the buggy version returned 5)
    })
    void keepsCents(long amountCents, long expectedFeeCents) {
        assertEquals(expectedFeeCents, FeeCalculator.calculateFeeCents(amountCents));
    }

    @DisplayName("rejects zero and negative amounts")
    @ParameterizedTest(name = "{0} cents is rejected")
    @ValueSource(longs = {0, -1, -1000})
    void rejectsNonPositiveAmounts(long amountCents) {
        assertThrows(IllegalArgumentException.class,
                () -> FeeCalculator.calculateFeeCents(amountCents));
    }
}