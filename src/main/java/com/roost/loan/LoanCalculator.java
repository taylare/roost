package com.roost.loan;

import com.roost.money.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Builds a repayment schedule one period at a time.
 *
 * <p>The rules, in the order they apply each period:
 * <ol>
 *   <li>Interest accrues daily on the balance less any offset money (365-day year), and is rounded to cents
 *       once, when charged.</li>
 *   <li>A rate change applies from the first period that starts on or after its date, and the required
 *       repayment is then recalculated from the current balance and remaining term.</li>
 *   <li>The required repayment is never less than the interest, so the balance can never grow.</li>
 *   <li>The last repayment is whatever clears the loan.</li>
 * </ol>
 */
@Service
public class LoanCalculator {

    private static final BigDecimal DAYS_IN_YEAR = BigDecimal.valueOf(365);

    private final Clock clock;

    public LoanCalculator(Clock clock) {
        this.clock = clock;
    }

    public LoanResult calculate(LoanRequest request) {
        LoanRequest loan = request.startDate() == null ? request.startingOn(LocalDate.now(clock)) : request;

        List<ScheduleRow> schedule = schedule(loan);
        List<ScheduleRow> baseline = schedule(loan.withoutOffsetOrExtra());

        return new LoanResult(summarise(loan, schedule, baseline), schedule);
    }

    private List<ScheduleRow> schedule(LoanRequest loan) {
        int perYear = loan.frequency().perYear();
        int totalPeriods = loan.termYears() * perYear;
        int interestOnlyPeriods = loan.interestOnlyYears() * perYear;

        List<ScheduleRow> rows = new ArrayList<>();
        BigDecimal balance = Money.round(loan.amount());
        BigDecimal levelRepayment = null;
        BigDecimal rateOfLevelRepayment = null;

        for (int number = 1; number <= totalPeriods && balance.signum() > 0; number++) {
            LocalDate from = loan.frequency().dueDate(loan.startDate(), number - 1);
            LocalDate due = loan.frequency().dueDate(loan.startDate(), number);
            int days = (int) ChronoUnit.DAYS.between(from, due);
            BigDecimal rate = rateOn(loan, from);

            // 1. Interest for this period, after the offset money
            BigDecimal bearing = balance.subtract(loan.offsetBalance()).max(Money.ZERO);
            BigDecimal interest = Money.round(bearing
                    .multiply(Money.fraction(rate))
                    .multiply(BigDecimal.valueOf(days))
                    .divide(DAYS_IN_YEAR, Money.WORKING));

            // 2. The required repayment: interest alone, or the level repayment for the current rate
            BigDecimal required;
            if (number <= interestOnlyPeriods) {
                required = interest;
            } else {
                if (levelRepayment == null || rate.compareTo(rateOfLevelRepayment) != 0) {
                    levelRepayment = RepaymentFormula.levelRepayment(balance, rate, perYear, totalPeriods - number + 1);
                    rateOfLevelRepayment = rate;
                }
                required = levelRepayment.max(interest);
            }

            // 3. Add any extra, but never pay more than is owed; the final period clears the loan
            BigDecimal owed = balance.add(interest);
            BigDecimal repayment = required.add(loan.extraRepayment()).min(owed);
            if (number == totalPeriods) {
                repayment = owed;
            }
            repayment = Money.round(repayment);

            BigDecimal principal = repayment.subtract(interest);
            BigDecimal extra = number == totalPeriods
                    ? Money.ZERO
                    : Money.round(repayment.subtract(required).max(Money.ZERO));
            BigDecimal closing = balance.subtract(principal);

            rows.add(new ScheduleRow(number, due, rate, days, balance, Money.round(bearing),
                    interest, repayment, principal, extra, closing));
            balance = closing;
        }
        return rows;
    }

    /** The interest rate in force on a given date: the latest change that has started, else the original rate. */
    private BigDecimal rateOn(LoanRequest loan, LocalDate date) {
        BigDecimal rate = loan.annualRate();
        int latest = 0;
        for (RateChange change : loan.rateChanges()) {
            boolean started = !loan.startDate().plusMonths(change.afterMonths()).isAfter(date);
            if (started && change.afterMonths() >= latest) {
                latest = change.afterMonths();
                rate = change.annualRate();
            }
        }
        return rate;
    }

    private LoanSummary summarise(LoanRequest loan, List<ScheduleRow> rows, List<ScheduleRow> baseline) {
        BigDecimal interest = total(rows, true);
        int perYear = loan.frequency().perYear();
        int interestOnlyPeriods = loan.interestOnlyYears() * perYear;

        // The final repayment can be a small odd amount, so it is left out of "highest"
        BigDecimal highest = rows.stream()
                .limit(Math.max(1, rows.size() - 1))
                .map(ScheduleRow::repayment)
                .reduce(Money.ZERO, BigDecimal::max);

        BigDecimal afterInterestOnly = interestOnlyPeriods > 0 && rows.size() > interestOnlyPeriods
                ? rows.get(interestOnlyPeriods).repayment()
                : null;

        return new LoanSummary(
                rows.getFirst().repayment(),
                highest,
                afterInterestOnly,
                interest,
                total(rows, false),
                rows.size(),
                rows.getLast().date(),
                total(baseline, true).subtract(interest).max(Money.ZERO),
                Math.max(0, (baseline.size() - rows.size()) * 12 / perYear));
    }

    private BigDecimal total(List<ScheduleRow> rows, boolean interestOnly) {
        return rows.stream()
                .map(row -> interestOnly ? row.interest() : row.repayment())
                .reduce(Money.ZERO, BigDecimal::add);
    }
}
