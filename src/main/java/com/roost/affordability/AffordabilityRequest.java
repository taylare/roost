package com.roost.affordability;

import com.roost.money.Money;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * A household asking for a loan.
 *
 * @param annualIncomes one gross yearly income per adult applicant
 * @param propertyValue optional; without it the loan-to-value rule is skipped
 */
public record AffordabilityRequest(
        @NotNull @Size(min = 1, max = 4) List<@NotNull @DecimalMin("0") @DecimalMax("10000000") BigDecimal> annualIncomes,
        @DecimalMin("0") @DecimalMax("1000000") BigDecimal monthlyExpenses,
        @DecimalMin("0") @DecimalMax("1000000") BigDecimal monthlyDebtRepayments,
        @DecimalMin("0") @DecimalMax("10000000") BigDecimal creditCardLimits,
        @Min(0) @Max(20) int dependants,
        @NotNull @DecimalMin("1000") @DecimalMax("10000000") BigDecimal loanAmount,
        @NotNull @DecimalMin("0") @DecimalMax("25") BigDecimal annualRate,
        @Min(1) @Max(40) int termYears,
        @DecimalMin("1000") @DecimalMax("100000000") BigDecimal propertyValue) {

    public AffordabilityRequest {
        monthlyExpenses = monthlyExpenses == null ? Money.ZERO : monthlyExpenses;
        monthlyDebtRepayments = monthlyDebtRepayments == null ? Money.ZERO : monthlyDebtRepayments;
        creditCardLimits = creditCardLimits == null ? Money.ZERO : creditCardLimits;
    }
}
