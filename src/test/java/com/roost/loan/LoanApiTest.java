package com.roost.loan;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LoanApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void calculatesAScheduleFromTheThreeRequiredFields() throws Exception {
        mvc.perform(post("/api/loans/calculate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 500000, "annualRate": 6, "termYears": 30}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.firstRepayment").value(2997.75))
                .andExpect(jsonPath("$.schedule.length()").value(360));
    }

    @Test
    void namesEveryInvalidField() throws Exception {
        mvc.perform(post("/api/loans/calculate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 5, "annualRate": 90, "termYears": 30}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.annualRate").exists());
    }
}
