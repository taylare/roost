package com.roost.affordability;

import com.roost.money.Money;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

/** A simplified income tax estimate: marginal brackets plus the Medicare levy, with no offsets. */
@Component
public class TaxCalculator {

    private final AffordabilityPolicy policy;

    public TaxCalculator(AffordabilityPolicy policy) {
        this.policy = policy;
    }

    public BigDecimal annualTax(BigDecimal income) {
        List<AffordabilityPolicy.TaxBracket> brackets = policy.taxBrackets();
        BigDecimal tax = BigDecimal.ZERO;

        // Each bracket taxes only the slice of income between its own floor and the next one
        for (int i = 0; i < brackets.size(); i++) {
            BigDecimal floor = brackets.get(i).over();
            BigDecimal ceiling = i + 1 < brackets.size() ? brackets.get(i + 1).over() : income;
            BigDecimal slice = income.min(ceiling).subtract(floor).max(BigDecimal.ZERO);
            tax = tax.add(slice.multiply(Money.fraction(brackets.get(i).rate())));
        }
        return Money.round(tax.add(income.multiply(Money.fraction(policy.medicareLevy()))));
    }
}
