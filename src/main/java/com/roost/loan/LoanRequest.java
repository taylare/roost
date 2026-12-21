package com.roost.loan;

import com.roost.money.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Everything needed to build a repayment schedule. Only the amount, rate and term are required.
 *
 * @param extraRepayment paid on top of every required repayment
 * @param offsetBalance  money held in an offset account; no interest is charged on that much of the loan
 */
public record LoanRequest(
        @NotNull @DecimalMin("1000") @DecimalMax("10000000") BigDecimal amount,
        @NotNull @DecimalMin("0") @DecimalMax("25") BigDecimal annualRate,
        @Min(1) @Max(40) int termYears,
        Frequency frequency,
        @Min(0) @Max(10) int interestOnlyYears,
        @DecimalMin("0") @DecimalMax("10000000") BigDecimal offsetBalance,
        @DecimalMin("0") @DecimalMax("100000") BigDecimal extraRepayment,
        @Size(max = 20) List<@Valid @NotNull RateChange> rateChanges,
        LocalDate startDate) {

    public LoanRequest {
        frequency = frequency == null ? Frequency.MONTHLY : frequency;
        offsetBalance = offsetBalance == null ? Money.ZERO : offsetBalance;
        extraRepayment = extraRepayment == null ? Money.ZERO : extraRepayment;
        rateChanges = rateChanges == null ? List.of() : List.copyOf(rateChanges);
    }

    @AssertTrue(message = "the interest-only period must be shorter than the loan term")
    public boolean isInterestOnlyShorterThanTerm() {
        return interestOnlyYears < termYears;
    }

    /** The same loan with no offset money and no extra repayments, used to measure what they save. */
    public LoanRequest withoutOffsetOrExtra() {
        return new LoanRequest(amount, annualRate, termYears, frequency, interestOnlyYears,
                Money.ZERO, Money.ZERO, rateChanges, startDate);
    }

    public LoanRequest startingOn(LocalDate date) {
        return new LoanRequest(amount, annualRate, termYears, frequency, interestOnlyYears,
                offsetBalance, extraRepayment, rateChanges, date);
    }
}
