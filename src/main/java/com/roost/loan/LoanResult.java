package com.roost.loan;

import java.util.List;

public record LoanResult(LoanSummary summary, List<ScheduleRow> schedule) {
}
