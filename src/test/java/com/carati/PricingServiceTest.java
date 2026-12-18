package com.carati;

import com.carati.service.PricingService;
import com.carati.validation.PhoneNumbers;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Plain unit tests: no Spring, no database. */
class PricingServiceTest {

    @Test
    void priceIsGoldPlusMakingTimesWeightPlusStones() {
        // Classic Gold Band from the Node.js seed: 18K at 5000/g, making 220/g, 3.2 g, no stones.
        // (5000 + 220) x 3.2 + 0 = 16704.00
        BigDecimal price = PricingService.calculate(new BigDecimal("5000"), new BigDecimal("220.00"),
                new BigDecimal("3.200"), new BigDecimal("0.00"));
        assertEquals(new BigDecimal("16704.00"), price);
    }

    @Test
    void priceRoundsHalfUpToTwoDecimals() {
        // (5000 + 450) x 3.333 + 9500 = 27664.85 exactly; 3.3335 g gives 27667.575 -> 27667.58
        assertEquals(new BigDecimal("27667.58"), PricingService.calculate(new BigDecimal("5000"),
                new BigDecimal("450"), new BigDecimal("3.3335"), new BigDecimal("9500")));
    }

    @Test
    void phoneNumbersBecomeInternational() {
        assertEquals(Optional.of("+201001234567"), PhoneNumbers.normalize("010 0123 4567"));
        assertEquals(Optional.of("+201001234567"), PhoneNumbers.normalize("+20 100-123-4567"));
        assertEquals(Optional.of("+201001234567"), PhoneNumbers.normalize("00201001234567"));
        assertEquals(Optional.empty(), PhoneNumbers.normalize("12345"));
        assertEquals(Optional.empty(), PhoneNumbers.normalize("not a phone"));
    }
}
