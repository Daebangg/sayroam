package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"applicationId", "recruitmentId", "roomId", "messageId", "outcomeMessageId", "applicant", "status"})
public record RecruitmentApplicationResponse(
        long applicationId,
        long recruitmentId,
        long roomId,
        @Schema(description = "참여 신청 메시지 ID. 메시지 연결 전 신청은 null", types = {"integer", "null"}, format = "int64")
        Long messageId,
        @Schema(description = "수락·거절·신청 취소 결과 메시지 ID. 연결된 메시지가 없으면 null",
                types = {"integer", "null"}, format = "int64")
        Long outcomeMessageId,
        RecruitmentProfileResponse applicant,
        @Schema(description = "CONDITIONS_CHANGED는 여행지·기간·나이·성별 조건 변경으로 취소된 신청, CLOSED는 여행 확정으로 마감된 신청입니다.")
        RecruitmentApplication.Status status
) {
    public static RecruitmentApplicationResponse from(RecruitmentApplicationResult result) {
        return new RecruitmentApplicationResponse(result.applicationId(), result.recruitmentId(), result.roomId(),
                result.messageId(), result.outcomeMessageId(), RecruitmentProfileResponse.from(result.applicant()),
                result.status());
    }
}
