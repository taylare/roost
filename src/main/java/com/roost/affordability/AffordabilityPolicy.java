package com.roost.affordability;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The lending thresholds, read from application.yml so policy can change without changing code. */
@ConfigurationProperties("roost.affordability")
public record AffordabilityPolicy(
        BigDecimal rateBuffer,
        BigDecimal maxRepaymentToIncome,
        BigDecimal warnRepaymentToIncome,
        BigDecimal maxDebtToIncome,
        BigDecimal warnDebtToIncome,
        BigDecimal maxLoanToValue,
        BigDecimal insuranceLoanToValue,
        BigDecimal creditCardMonthly,
        BigDecimal singleLivingFloor,
        BigDecimal extraAdultFloor,
        BigDecimal dependantFloor,
        BigDecimal minimumSurplus,
        BigDecimal medicareLevy,
        List<TaxBracket> taxBrackets) {

    /** Income above {@code over} is taxed at {@code rate} per cent, up to the next bracket. */
    public record TaxBracket(BigDecimal over, BigDecimal rate) {
    }
}
