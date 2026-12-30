package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"applicationId", "recruitmentId", "roomId", "applicant", "status"})
public record RecruitmentApplicationResponse(
        long applicationId,
        long recruitmentId,
        long roomId,
        RecruitmentProfileResponse applicant,
        @Schema(description = "CONDITIONS_CHANGED는 여행지·기간 변경으로 취소된 신청, CLOSED는 여행 확정으로 마감된 신청입니다.")
        RecruitmentApplication.Status status
) {
    public static RecruitmentApplicationResponse from(RecruitmentApplicationResult result) {
        return new RecruitmentApplicationResponse(result.applicationId(), result.recruitmentId(), result.roomId(),
                RecruitmentProfileResponse.from(result.applicant()), result.status());
    }
}
