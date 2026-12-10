package com.kronos.web.dto;

import com.kronos.enums.SubjectType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class SubjectDto {
    private Long id;

    @NotBlank
    private String subjectCode;

    @NotBlank
    private String name;

    @Positive
    private int weight;

    @Positive
    private int slotDuration;

    @NotNull
    private SubjectType subjectType;
}
