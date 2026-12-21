package com.roost.loan;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** A new interest rate that takes effect a number of months after the loan starts. */
public record RateChange(
        @Min(1) @Max(480) int afterMonths,
        @NotNull @DecimalMin("0") @DecimalMax("25") BigDecimal annualRate) {
}
