package com.daebangg.sayroam.recruitment.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record RespondRecruitmentApplicationRequest(
        @Schema(description = "방장의 수락 또는 거절") @NotNull Decision status
) {
    public enum Decision { ACCEPTED, REJECTED }
}
