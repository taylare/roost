package com.roost.compare;

import com.roost.loan.LoanRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Between two and four scenarios. The first is the one the others are measured against. */
public record CompareRequest(@NotNull @Size(min = 2, max = 4) List<@Valid @NotNull Scenario> scenarios) {

    public record Scenario(@NotBlank @Size(max = 60) String name, @Valid @NotNull LoanRequest loan) {
    }
}
