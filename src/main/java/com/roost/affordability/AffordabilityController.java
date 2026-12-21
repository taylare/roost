package com.roost.affordability;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/affordability")
class AffordabilityController {

    private final AffordabilityService service;
    private final AffordabilityPolicy policy;

    AffordabilityController(AffordabilityService service, AffordabilityPolicy policy) {
        this.service = service;
        this.policy = policy;
    }

    @PostMapping
    AffordabilityResult assess(@Valid @RequestBody AffordabilityRequest request) {
        return service.assess(request);
    }

    /** The rules in force, so nothing about a decision is hidden. */
    @GetMapping("/policy")
    AffordabilityPolicy policy() {
        return policy;
    }
}
