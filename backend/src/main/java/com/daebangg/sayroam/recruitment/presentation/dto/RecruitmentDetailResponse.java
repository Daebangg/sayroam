package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(requiredProperties = {"recruitment", "description", "participation", "chatAccess", "roomId", "tripId"})
public record RecruitmentDetailResponse(
        RecruitmentSummaryResponse recruitment,
        String description,
        @Schema(description = "조회자의 참여 상태") RecruitmentDetailResult.Participation participation,
        @Schema(description = "채팅 가능 여부와 제한 사유") RecruitmentDetailResult.ChatAccess chatAccess,
        @Schema(description = "조회자가 참여 중인 대화방 ID", types = {"integer", "null"}, format = "int64")
        @Nullable Long roomId,
        @Schema(description = "조회자가 접근할 수 있는 확정 여행 ID", types = {"integer", "null"}, format = "int64")
        @Nullable Long tripId
) {
    public static RecruitmentDetailResponse from(RecruitmentDetailResult result) {
        return new RecruitmentDetailResponse(RecruitmentSummaryResponse.from(result.recruitment()), result.description(),
                result.participation(), result.chatAccess(), result.roomId(), result.tripId());
    }
}
