package com.roost.affordability;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TaxCalculatorTest {

    @Autowired
    private TaxCalculator tax;

    @Test
    void taxesEachSliceAtItsOwnRate() {
        // 4,288 on the 16% slice + 16,500 on the 30% slice + 2,000 Medicare levy
        assertThat(tax.annualTax(new BigDecimal("100000"))).isEqualByComparingTo("22788");
    }

    @Test
    void chargesOnlyTheLevyBelowTheTaxFreeThreshold() {
        assertThat(tax.annualTax(new BigDecimal("10000"))).isEqualByComparingTo("200");
    }
}
