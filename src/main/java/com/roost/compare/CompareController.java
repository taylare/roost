package com.roost.compare;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CompareController {

    private final CompareService service;

    CompareController(CompareService service) {
        this.service = service;
    }

    @PostMapping("/api/loans/compare")
    CompareResult compare(@Valid @RequestBody CompareRequest request) {
        return service.compare(request);
    }
}
