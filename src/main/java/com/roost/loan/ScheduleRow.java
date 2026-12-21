package com.roost.loan;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One repayment, with every number needed to check it by hand:
 * {@code interest = interestBearingBalance * annualRate / 100 * days / 365}.
 */
public record ScheduleRow(
        int number,
        LocalDate date,
        BigDecimal annualRate,
        int days,
        BigDecimal openingBalance,
        BigDecimal interestBearingBalance,
        BigDecimal interest,
        BigDecimal repayment,
        BigDecimal principal,
        BigDecimal extra,
        BigDecimal closingBalance) {
}
