package com.roost.affordability;

import java.math.BigDecimal;
import java.util.List;

/**
 * The decision and everything behind it. All repayments and incomes are monthly.
 *
 * @param maximumLoan the largest loan that would fail no rule, to the nearest hundred dollars below
 */
public record AffordabilityResult(
        Decision decision,
        String headline,
        BigDecimal assessmentRate,
        BigDecimal actualRepayment,
        BigDecimal assessedRepayment,
        BigDecimal grossIncome,
        BigDecimal netIncome,
        BigDecimal livingCosts,
        BigDecimal otherDebts,
        List<Rule> rules,
        BigDecimal maximumLoan) {

    public enum Decision { APPROVED, NEEDS_REVIEW, DECLINED }

    public enum Status { PASS, WARN, FAIL }

    public enum Unit { PERCENT, TIMES, DOLLARS }

    /** One policy check: what was measured, what the limit is, and why it matters. */
    public record Rule(String code, String title, Status status, BigDecimal actual, BigDecimal limit, Unit unit,
                       String explanation) {
    }
}
