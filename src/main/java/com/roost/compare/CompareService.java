package com.roost.compare;

import com.roost.loan.LoanCalculator;
import com.roost.loan.LoanResult;
import com.roost.loan.ScheduleRow;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CompareService {

    private final LoanCalculator calculator;

    public CompareService(LoanCalculator calculator) {
        this.calculator = calculator;
    }

    public CompareResult compare(CompareRequest request) {
        List<LoanResult> results = request.scenarios().stream()
                .map(scenario -> calculator.calculate(scenario.loan()))
                .toList();

        LoanResult base = results.getFirst();
        List<CompareResult.Outcome> outcomes = new ArrayList<>();

        for (int i = 0; i < results.size(); i++) {
            LoanResult result = results.get(i);
            var scenario = request.scenarios().get(i);

            outcomes.add(new CompareResult.Outcome(
                    scenario.name(),
                    result.summary(),
                    result.summary().totalInterest().subtract(base.summary().totalInterest()),
                    result.summary().firstRepayment().subtract(base.summary().firstRepayment()),
                    months(result, scenario.loan().frequency().perYear())
                            - months(base, request.scenarios().getFirst().loan().frequency().perYear()),
                    balanceByYear(result.schedule(), scenario.loan().frequency().perYear())));
        }
        return new CompareResult(outcomes);
    }

    private int months(LoanResult result, int perYear) {
        return result.schedule().size() * 12 / perYear;
    }

    /** Thins a schedule of up to a couple of thousand rows down to one point per year, enough for a chart. */
    private List<BigDecimal> balanceByYear(List<ScheduleRow> rows, int perYear) {
        List<BigDecimal> points = new ArrayList<>();
        points.add(rows.getFirst().openingBalance());
        for (int i = perYear - 1; i < rows.size(); i += perYear) {
            points.add(rows.get(i).closingBalance());
        }
        // A loan that ends part way through a year still needs its final zero
        if (rows.size() % perYear != 0) {
            points.add(rows.getLast().closingBalance());
        }
        return points;
    }
}
