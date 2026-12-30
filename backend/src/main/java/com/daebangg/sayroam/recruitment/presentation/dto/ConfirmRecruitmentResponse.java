package com.daebangg.sayroam.recruitment.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"tripId"})
public record ConfirmRecruitmentResponse(@Schema(description = "확정된 여행 ID") long tripId) {
}
