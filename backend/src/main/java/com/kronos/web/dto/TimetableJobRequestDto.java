package com.kronos.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TimetableJobRequestDto {
    @NotBlank
    private String jobName;

    @NotNull
    @Valid
    private PreferencesPayloadDto preferences;

    @Min(1)
    @Max(6)
    private int weekDays;

    @Positive
    private int maxSlots;

    @Min(0)
    private int lunchStart;
}