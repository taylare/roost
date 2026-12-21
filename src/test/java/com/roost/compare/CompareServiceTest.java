package com.roost.compare;

import static org.assertj.core.api.Assertions.assertThat;

import com.roost.loan.Frequency;
import com.roost.loan.LoanCalculator;
import com.roost.loan.LoanRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompareServiceTest {

    private final CompareService service = new CompareService(new LoanCalculator(Clock.systemUTC()));

    private static CompareRequest.Scenario scenario(String name, String rate, String extra) {
        return new CompareRequest.Scenario(name, new LoanRequest(new BigDecimal("400000"), new BigDecimal(rate), 25,
                Frequency.MONTHLY, 0, null, new BigDecimal(extra), null, LocalDate.of(2026, 1, 1)));
    }

    @Test
    void measuresEveryScenarioAgainstTheFirst() {
        List<CompareResult.Outcome> outcomes = service.compare(new CompareRequest(List.of(
                scenario("Now", "6", "0"),
                scenario("Rates up", "7", "0"),
                scenario("Pay extra", "6", "300")))).scenarios();

        assertThat(outcomes.get(0).interestDifference()).isEqualByComparingTo("0");
        assertThat(outcomes.get(1).repaymentDifference()).isPositive();
        assertThat(outcomes.get(1).interestDifference()).isPositive();
        assertThat(outcomes.get(2).interestDifference()).isNegative();
        assertThat(outcomes.get(2).monthsDifference()).isNegative();
        assertThat(outcomes.get(0).balanceByYear()).hasSize(26);
        assertThat(outcomes.get(2).balanceByYear().getLast()).isEqualByComparingTo("0");
    }
}
