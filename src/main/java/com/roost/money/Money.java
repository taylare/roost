package com.roost.money;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * The rounding rules for the whole application, kept in one place.
 *
 * <p>Money is always a {@link BigDecimal}, never a double. Intermediate steps keep 34 significant digits
 * ({@link #WORKING}); an amount is only rounded to cents, half up, at the moment it would be charged or paid.
 */
public final class Money {

    public static final int CENTS = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final MathContext WORKING = MathContext.DECIMAL128;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(CENTS);

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Money() {
    }

    /** Rounds an amount to whole cents. */
    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(CENTS, ROUNDING);
    }

    /** Turns a percentage such as 6.00 into the fraction 0.06. */
    public static BigDecimal fraction(BigDecimal percent) {
        return percent.divide(HUNDRED, WORKING);
    }
}
