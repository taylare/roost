package com.roost.affordability;

import static com.roost.affordability.AffordabilityResult.Decision.APPROVED;
import static com.roost.affordability.AffordabilityResult.Decision.DECLINED;
import static com.roost.affordability.AffordabilityResult.Decision.NEEDS_REVIEW;
import static com.roost.affordability.AffordabilityResult.Status.FAIL;
import static com.roost.affordability.AffordabilityResult.Status.PASS;
import static com.roost.affordability.AffordabilityResult.Status.WARN;

import com.roost.affordability.AffordabilityResult.Rule;
import com.roost.affordability.AffordabilityResult.Unit;
import com.roost.loan.RepaymentFormula;
import com.roost.money.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Checks a household against the lending policy and explains every result. */
@Service
public class AffordabilityService {

    private static final BigDecimal MONTHS = BigDecimal.valueOf(12);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final AffordabilityPolicy policy;
    private final TaxCalculator tax;

    public AffordabilityService(AffordabilityPolicy policy, TaxCalculator tax) {
        this.policy = policy;
        this.tax = tax;
    }

    /** The parts of the household's budget that do not depend on the loan size. */
    private record Budget(BigDecimal grossAnnual, BigDecimal gross, BigDecimal net, BigDecimal living,
                          BigDecimal debts) {
    }

    public AffordabilityResult assess(AffordabilityRequest request) {
        Budget budget = budget(request);
        BigDecimal assessmentRate = request.annualRate().add(policy.rateBuffer());
        List<Rule> rules = rules(request, budget, request.loanAmount());

        var decision = rules.stream().anyMatch(rule -> rule.status() == FAIL) ? DECLINED
                : rules.stream().anyMatch(rule -> rule.status() == WARN) ? NEEDS_REVIEW
                : APPROVED;

        String headline = switch (decision) {
            case APPROVED -> "This loan fits comfortably within every rule.";
            case NEEDS_REVIEW -> "This loan is possible, but a person would want to look at it: "
                    + firstProblem(rules, WARN);
            case DECLINED -> "Declined because " + firstProblem(rules, FAIL);
        };

        return new AffordabilityResult(decision, headline, assessmentRate,
                repayment(request.loanAmount(), request.annualRate(), request.termYears()),
                repayment(request.loanAmount(), assessmentRate, request.termYears()),
                budget.gross(), budget.net(), budget.living(), budget.debts(), rules, maximumLoan(request, budget));
    }

    private Budget budget(AffordabilityRequest request) {
        BigDecimal grossAnnual = request.annualIncomes().stream().reduce(Money.ZERO, BigDecimal::add);
        // Tax is per person, so two incomes are taxed separately
        BigDecimal netAnnual = request.annualIncomes().stream()
                .map(income -> income.subtract(tax.annualTax(income)))
                .reduce(Money.ZERO, BigDecimal::add);

        // People tend to under-report spending, so declared costs never go below a floor for the household size
        BigDecimal floor = policy.singleLivingFloor()
                .add(policy.extraAdultFloor().multiply(BigDecimal.valueOf(request.annualIncomes().size() - 1L)))
                .add(policy.dependantFloor().multiply(BigDecimal.valueOf(request.dependants())));

        BigDecimal cardRepayment = request.creditCardLimits().multiply(Money.fraction(policy.creditCardMonthly()));

        return new Budget(grossAnnual, monthly(grossAnnual), monthly(netAnnual),
                Money.round(request.monthlyExpenses().max(floor)),
                Money.round(request.monthlyDebtRepayments().add(cardRepayment)));
    }

    private List<Rule> rules(AffordabilityRequest request, Budget budget, BigDecimal loan) {
        BigDecimal assessmentRate = request.annualRate().add(policy.rateBuffer());
        BigDecimal assessed = repayment(loan, assessmentRate, request.termYears());
        List<Rule> rules = new ArrayList<>();

        // 1. Share of income going to debt
        BigDecimal commitments = assessed.add(budget.debts());
        BigDecimal share = budget.gross().signum() == 0 ? HUNDRED : percentage(commitments, budget.gross());
        rules.add(new Rule("REPAYMENT_TO_INCOME", "Repayments compared with income",
                status(share, policy.warnRepaymentToIncome(), policy.maxRepaymentToIncome()),
                share, policy.maxRepaymentToIncome(), Unit.PERCENT,
                "Debt repayments would be " + money(commitments) + " a month, " + share + "% of income. The limit is "
                        + policy.maxRepaymentToIncome() + "%."));

        // 2. Money left over after living costs
        BigDecimal surplus = budget.net().subtract(budget.living()).subtract(commitments);
        rules.add(new Rule("MONTHLY_SURPLUS", "Money left over each month",
                surplus.signum() < 0 ? FAIL : surplus.compareTo(policy.minimumSurplus()) < 0 ? WARN : PASS,
                surplus, policy.minimumSurplus(), Unit.DOLLARS,
                surplus.signum() < 0
                        ? "After tax, living costs and repayments, the budget would be short " + money(surplus.negate())
                                + " a month."
                        : "After tax, living costs and repayments, " + money(surplus) + " would be left each month."));

        // 3. Total debt compared with yearly income
        BigDecimal debt = loan.add(request.creditCardLimits());
        BigDecimal multiple = budget.grossAnnual().signum() == 0
                ? HUNDRED
                : debt.divide(budget.grossAnnual(), 1, RoundingMode.HALF_UP);
        rules.add(new Rule("DEBT_TO_INCOME", "Total debt compared with yearly income",
                status(multiple, policy.warnDebtToIncome(), policy.maxDebtToIncome()),
                multiple, policy.maxDebtToIncome(), Unit.TIMES,
                "The loan and card limits come to " + multiple + " times yearly income. The limit is "
                        + policy.maxDebtToIncome() + "."));

        // 4. Deposit size, only when the property value is known
        if (request.propertyValue() != null) {
            BigDecimal lvr = percentage(loan, request.propertyValue());
            rules.add(new Rule("LOAN_TO_VALUE", "Loan compared with the property value",
                    status(lvr, policy.insuranceLoanToValue(), policy.maxLoanToValue()),
                    lvr, policy.maxLoanToValue(), Unit.PERCENT,
                    lvr.compareTo(policy.maxLoanToValue()) > 0
                            ? "The loan is " + lvr + "% of the property value. A bigger deposit is needed."
                            : lvr.compareTo(policy.insuranceLoanToValue()) > 0
                                    ? "The loan is " + lvr + "% of the property value, so lenders mortgage insurance "
                                            + "would usually apply."
                                    : "The loan is " + lvr + "% of the property value."));
        }
        return rules;
    }

    /**
     * Every rule only gets harder as the loan grows, so the largest acceptable loan can be found by
     * repeatedly halving the range. It searches in hundreds of dollars.
     */
    private BigDecimal maximumLoan(AffordabilityRequest request, Budget budget) {
        long low = 0;
        long high = 200_000; // 20 million dollars, in hundreds

        while (low < high) {
            long middle = (low + high + 1) / 2;
            boolean acceptable = rules(request, budget, BigDecimal.valueOf(middle * 100)).stream()
                    .noneMatch(rule -> rule.status() == FAIL);
            if (acceptable) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return Money.round(BigDecimal.valueOf(low * 100));
    }

    private static AffordabilityResult.Status status(BigDecimal actual, BigDecimal warnAbove, BigDecimal failAbove) {
        return actual.compareTo(failAbove) > 0 ? FAIL : actual.compareTo(warnAbove) > 0 ? WARN : PASS;
    }

    private static BigDecimal repayment(BigDecimal loan, BigDecimal rate, int years) {
        return RepaymentFormula.levelRepayment(loan, rate, 12, years * 12);
    }

    private static BigDecimal monthly(BigDecimal annual) {
        return annual.divide(MONTHS, Money.CENTS, Money.ROUNDING);
    }

    private static BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }

    private static String money(BigDecimal amount) {
        return String.format(Locale.US, "$%,.0f", amount);
    }

    /** The explanation of the first rule with the given status, used as the reason in the headline. */
    private static String firstProblem(List<Rule> rules, AffordabilityResult.Status status) {
        String explanation = rules.stream()
                .filter(rule -> rule.status() == status)
                .findFirst()
                .map(Rule::explanation)
                .orElse("");
        return Character.toLowerCase(explanation.charAt(0)) + explanation.substring(1);
    }
}
