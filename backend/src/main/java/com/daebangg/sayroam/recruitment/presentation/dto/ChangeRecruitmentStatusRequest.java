package com.daebangg.sayroam.recruitment.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeRecruitmentStatusRequest(
        @Schema(description = "CLOSED는 모집 마감, OPEN은 모집 재개") @NotNull Status status
) {
    public enum Status { OPEN, CLOSED }
}
