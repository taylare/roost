package com.roost.loan;

import com.roost.money.Money;
import java.math.BigDecimal;

/** The standard annuity formula: the level repayment that clears a balance in a given number of payments. */
public final class RepaymentFormula {

    private RepaymentFormula() {
    }

    /**
     * {@code repayment = balance * r / (1 - (1 + r)^-n)}, where r is the rate for one period.
     *
     * @param annualRate percentage per year, for example 6.00
     */
    public static BigDecimal levelRepayment(BigDecimal balance, BigDecimal annualRate, int perYear, int payments) {
        BigDecimal rate = Money.fraction(annualRate).divide(BigDecimal.valueOf(perYear), Money.WORKING);

        // With no interest the formula would divide by zero; the loan is just split evenly
        if (rate.signum() == 0) {
            return balance.divide(BigDecimal.valueOf(payments), Money.CENTS, Money.ROUNDING);
        }

        BigDecimal growth = BigDecimal.ONE.add(rate).pow(payments, Money.WORKING);
        BigDecimal discount = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(growth, Money.WORKING));
        return Money.round(balance.multiply(rate, Money.WORKING).divide(discount, Money.WORKING));
    }
}
