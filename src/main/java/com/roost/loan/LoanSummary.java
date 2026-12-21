package com.roost.loan;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The headline figures.
 *
 * @param firstRepayment              what is paid each period at the start, including any extra
 * @param highestRepayment            the largest regular repayment, which shows the effect of rate rises
 * @param repaymentAfterInterestOnly  the first repayment once interest-only ends, or null if there is none
 * @param interestSaved               compared with the same loan with no offset and no extra repayments
 */
public record LoanSummary(
        BigDecimal firstRepayment,
        BigDecimal highestRepayment,
        BigDecimal repaymentAfterInterestOnly,
        BigDecimal totalInterest,
        BigDecimal totalRepaid,
        int repayments,
        LocalDate payoffDate,
        BigDecimal interestSaved,
        int monthsSaved) {
}
