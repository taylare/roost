package com.roost.loan;

import java.time.LocalDate;

/** How often repayments are made. */
public enum Frequency {
    WEEKLY(52),
    FORTNIGHTLY(26),
    MONTHLY(12);

    private final int perYear;

    Frequency(int perYear) {
        this.perYear = perYear;
    }

    public int perYear() {
        return perYear;
    }

    /**
     * The date of the nth repayment. Monthly dates are counted from the start date each time, so a loan
     * starting on the 31st returns to the 31st after February instead of sticking to the 28th.
     */
    public LocalDate dueDate(LocalDate start, int number) {
        return switch (this) {
            case WEEKLY -> start.plusWeeks(number);
            case FORTNIGHTLY -> start.plusWeeks(2L * number);
            case MONTHLY -> start.plusMonths(number);
        };
    }
}
