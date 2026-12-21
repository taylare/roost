package com.roost.affordability;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AffordabilityServiceTest {

    @Autowired
    private AffordabilityService service;

    private static AffordabilityRequest household(String income, String loan, String propertyValue) {
        return new AffordabilityRequest(List.of(new BigDecimal(income)), new BigDecimal("2500"), null, null, 0,
                new BigDecimal(loan), new BigDecimal("6"), 30,
                propertyValue == null ? null : new BigDecimal(propertyValue));
    }

    @Test
    void approvesAModestLoanOnAGoodIncome() {
        AffordabilityResult result = service.assess(household("180000", "400000", "700000"));

        assertThat(result.decision()).isEqualTo(AffordabilityResult.Decision.APPROVED);
        assertThat(result.assessmentRate()).isEqualByComparingTo("9.00");
        assertThat(result.assessedRepayment()).isGreaterThan(result.actualRepayment());
    }

    @Test
    void declinesAndSaysWhy() {
        AffordabilityResult result = service.assess(household("80000", "700000", null));

        assertThat(result.decision()).isEqualTo(AffordabilityResult.Decision.DECLINED);
        assertThat(result.headline()).startsWith("Declined because").contains("35%");
    }

    @Test
    void theMaximumLoanPassesAndAHundredDollarsMoreDoesNot() {
        BigDecimal maximum = service.assess(household("120000", "500000", null)).maximumLoan();

        assertThat(service.assess(household("120000", maximum.toPlainString(), null)).decision())
                .isNotEqualTo(AffordabilityResult.Decision.DECLINED);
        assertThat(service.assess(household("120000", maximum.add(new BigDecimal("100")).toPlainString(), null))
                .decision()).isEqualTo(AffordabilityResult.Decision.DECLINED);
    }

    @Test
    void flagsASmallDepositForReview() {
        AffordabilityResult result = service.assess(household("250000", "540000", "600000"));

        assertThat(result.decision()).isEqualTo(AffordabilityResult.Decision.NEEDS_REVIEW);
        assertThat(result.headline()).contains("mortgage insurance");
    }

    @Test
    void noIncomeMeansNoLoan() {
        assertThat(service.assess(household("0", "100000", null)).maximumLoan()).isEqualByComparingTo("0");
    }
}
