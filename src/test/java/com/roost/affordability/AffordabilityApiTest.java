package com.roost.affordability;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AffordabilityApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsADecisionWithEveryRule() throws Exception {
        mvc.perform(post("/api/affordability").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"annualIncomes": [95000, 85000], "monthlyExpenses": 4000, "dependants": 1,
                                 "loanAmount": 600000, "annualRate": 6, "termYears": 30, "propertyValue": 800000}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").exists())
                .andExpect(jsonPath("$.rules.length()").value(4))
                .andExpect(jsonPath("$.maximumLoan").isNumber());
    }

    @Test
    void publishesThePolicy() throws Exception {
        mvc.perform(get("/api/affordability/policy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rateBuffer").value(3.00));
    }

    @Test
    void rejectsAHouseholdWithNoApplicants() throws Exception {
        mvc.perform(post("/api/affordability").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"annualIncomes": [], "loanAmount": 600000, "annualRate": 6, "termYears": 30}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.annualIncomes").exists());
    }
}
