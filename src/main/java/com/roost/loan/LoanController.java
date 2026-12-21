package com.roost.loan;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans")
class LoanController {

    private final LoanCalculator calculator;

    LoanController(LoanCalculator calculator) {
        this.calculator = calculator;
    }

    @PostMapping("/calculate")
    LoanResult calculate(@Valid @RequestBody LoanRequest request) {
        return calculator.calculate(request);
    }
}
