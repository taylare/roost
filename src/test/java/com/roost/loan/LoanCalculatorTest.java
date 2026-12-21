package com.roost.loan;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoanCalculatorTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 1);

    private final LoanCalculator calculator =
            new LoanCalculator(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private static LoanRequest loan(String amount, String rate, int years, int interestOnly,
                                    String offset, String extra, List<RateChange> changes) {
        return new LoanRequest(new BigDecimal(amount), new BigDecimal(rate), years, Frequency.MONTHLY,
                interestOnly, new BigDecimal(offset), new BigDecimal(extra), changes, START);
    }

    private static LoanRequest plain() {
        return loan("500000", "6.00", 30, 0, "0", "0", List.of());
    }

    @Test
    void levelRepaymentMatchesTheTextbookFigure() {
        assertThat(RepaymentFormula.levelRepayment(new BigDecimal("500000"), new BigDecimal("6"), 12, 360))
                .isEqualByComparingTo("2997.75");
    }

    @Test
    void interestAccruesDailyAndIsRoundedOnce() {
        ScheduleRow first = calculator.calculate(loan("100000", "6", 30, 0, "0", "0", List.of())).schedule().getFirst();

        assertThat(first.days()).isEqualTo(31);
        // 100000 * 0.06 * 31 / 365 = 509.589...
        assertThat(first.interest()).isEqualByComparingTo("509.59");
    }

    @Test
    void everyCentOfTheLoanIsAccountedFor() {
        LoanResult result = calculator.calculate(plain());

        BigDecimal principal = result.schedule().stream().map(ScheduleRow::principal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(principal).isEqualByComparingTo("500000");
        assertThat(result.schedule().getLast().closingBalance()).isEqualByComparingTo("0");
        assertThat(result.summary().totalRepaid())
                .isEqualByComparingTo(result.summary().totalInterest().add(new BigDecimal("500000")));
        assertThat(result.summary().repayments()).isEqualTo(360);
    }

    @Test
    void offsetMoneyReducesInterestAndShortensTheLoan() {
        LoanSummary summary = calculator.calculate(loan("500000", "6", 30, 0, "50000", "0", List.of())).summary();

        assertThat(summary.interestSaved()).isGreaterThan(new BigDecimal("50000"));
        assertThat(summary.monthsSaved()).isGreaterThan(24);
    }

    @Test
    void extraRepaymentsPayTheLoanOffSooner() {
        LoanSummary summary = calculator.calculate(loan("500000", "6", 30, 0, "0", "500", List.of())).summary();

        assertThat(summary.firstRepayment()).isEqualByComparingTo("3497.75");
        assertThat(summary.repayments()).isLessThan(300);
        assertThat(summary.interestSaved()).isPositive();
    }

    @Test
    void aRateRiseRaisesTheRepaymentFromThatMonth() {
        List<ScheduleRow> rows = calculator
                .calculate(loan("500000", "6", 30, 0, "0", "0", List.of(new RateChange(12, new BigDecimal("7")))))
                .schedule();

        assertThat(rows.get(11).repayment()).isEqualByComparingTo("2997.75");
        assertThat(rows.get(12).annualRate()).isEqualByComparingTo("7");
        assertThat(rows.get(12).repayment()).isGreaterThan(new BigDecimal("3300"));
        assertThat(rows.getLast().closingBalance()).isEqualByComparingTo("0");
    }

    @Test
    void interestOnlyLeavesTheBalanceUntouchedUntilItEnds() {
        LoanResult result = calculator.calculate(loan("500000", "6", 30, 5, "0", "0", List.of()));

        assertThat(result.schedule().get(59).closingBalance()).isEqualByComparingTo("500000");
        assertThat(result.summary().repaymentAfterInterestOnly()).isGreaterThan(result.summary().firstRepayment());
    }

    @Test
    void anOffsetLargerThanTheLoanMeansNoInterest() {
        LoanSummary summary = calculator.calculate(loan("100000", "6", 10, 0, "200000", "0", List.of())).summary();

        assertThat(summary.totalInterest()).isEqualByComparingTo("0");
    }

    @Test
    void aZeroRateLoanIsSplitEvenly() {
        LoanSummary summary = calculator.calculate(loan("12000", "0", 1, 0, "0", "0", List.of())).summary();

        assertThat(summary.firstRepayment()).isEqualByComparingTo("1000.00");
        assertThat(summary.totalRepaid()).isEqualByComparingTo("12000");
    }

    @Test
    void theBalanceNeverGrowsEvenAtExtremeRates() {
        List<ScheduleRow> rows = calculator.calculate(loan("500000", "25", 40, 0, "0", "0", List.of())).schedule();

        assertThat(rows).allSatisfy(row -> assertThat(row.closingBalance()).isLessThanOrEqualTo(row.openingBalance()));
    }
}
