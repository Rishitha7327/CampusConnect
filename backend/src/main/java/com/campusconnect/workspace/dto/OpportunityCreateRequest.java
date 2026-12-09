package com.campusconnect.workspace.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record OpportunityCreateRequest(
        @NotBlank @Size(max = 40) String type,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 200) String companyName,
        @Positive Integer departmentId,
        @Size(max = 10000) String description,
        @Size(max = 10000) String eligibilityCriteria,
        @Size(max = 200) String location,
        Boolean remote,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal stipendAmount,
        @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @Min(1) @Max(120) Integer durationMonths,
        @Size(max = 1024) String applyUrl,
        @FutureOrPresent LocalDateTime applicationDeadline,
        @Size(max = 20) List<@NotBlank @Size(max = 80) String> skills,
        @Size(max = 40) String category,
        @Size(max = 20) String workMode,
        @Size(max = 160) String stipendText,
        Boolean paid,
        @Size(max = 1024) String sourceUrl,
        Boolean adminConfirmed,
        Boolean active) {

    public OpportunityCreateRequest(
            String type,
            String title,
            String companyName,
            Integer departmentId,
            String description,
            String eligibilityCriteria,
            String location,
            Boolean remote,
            BigDecimal stipendAmount,
            String currency,
            Integer durationMonths,
            String applyUrl,
            LocalDateTime applicationDeadline,
            List<String> skills) {
        this(type, title, companyName, departmentId, description, eligibilityCriteria,
                location, remote, stipendAmount, currency, durationMonths, applyUrl,
                applicationDeadline, skills, null, null, null, null, null, Boolean.TRUE, Boolean.TRUE);
    }
}
