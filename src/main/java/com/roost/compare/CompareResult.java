package com.roost.compare;

import com.roost.loan.LoanSummary;
import java.math.BigDecimal;
import java.util.List;

public record CompareResult(List<Outcome> scenarios) {

    /**
     * @param interestDifference   total interest minus the first scenario's; negative means cheaper
     * @param repaymentDifference  first repayment minus the first scenario's
     * @param monthsDifference     months to pay off minus the first scenario's; negative means sooner
     * @param balanceByYear        the amount owing at the start and then at the end of each year
     */
    public record Outcome(
            String name,
            LoanSummary summary,
            BigDecimal interestDifference,
            BigDecimal repaymentDifference,
            int monthsDifference,
            List<BigDecimal> balanceByYear) {
    }
}
