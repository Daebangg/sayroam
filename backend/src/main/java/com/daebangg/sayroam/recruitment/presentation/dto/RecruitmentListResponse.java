package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(requiredProperties = {"recruitments", "hasNext"})
public record RecruitmentListResponse(List<RecruitmentSummaryResponse> recruitments, boolean hasNext) {
    public static RecruitmentListResponse from(RecruitmentPageResult result) {
        return new RecruitmentListResponse(result.recruitments().stream()
                .map(RecruitmentSummaryResponse::from).toList(), result.hasNext());
    }
}
