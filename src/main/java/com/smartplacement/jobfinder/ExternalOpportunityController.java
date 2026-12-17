package com.smartplacement.jobfinder;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/students/me/external-opportunities")
public class ExternalOpportunityController {

    private final HimalayasOpportunityService opportunityService;

    public ExternalOpportunityController(HimalayasOpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    @GetMapping
    public ExternalOpportunitySearchResponse search(
            @RequestParam
            @NotBlank
            @Size(max = 100)
            @Pattern(regexp = "^[^\\p{Cntrl}]+$")
            String role,
            @RequestParam(defaultValue = "")
            @Size(max = 200)
            @Pattern(regexp = "^[^\\p{Cntrl}]*$")
            String skills,
            @RequestParam(defaultValue = "IN")
            @Pattern(regexp = "(?i)^[A-Z]{2}$")
            String country,
            @RequestParam(defaultValue = "ANY") ExternalOpportunityExperience experience,
            @RequestParam(defaultValue = "ANY") ExternalOpportunityType opportunityType,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100) int page) {
        return opportunityService.search(role, skills, country, experience, opportunityType, page);
    }
}
