package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentChatResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(requiredProperties = {"roomId", "recruitment", "guest", "viewerIsHost", "participation", "application"})
public record RecruitmentChatResponse(
        long roomId,
        RecruitmentSummaryResponse recruitment,
        RecruitmentProfileResponse guest,
        boolean viewerIsHost,
        @Schema(description = "문의자의 모집 참여 상태") RecruitmentDetailResult.Participation participation,
        @Schema(description = "참여 신청 전에는 null", types = {"object", "null"})
        @Nullable RecruitmentApplicationResponse application
) {
    public static RecruitmentChatResponse from(RecruitmentChatResult result) {
        return new RecruitmentChatResponse(result.roomId(), RecruitmentSummaryResponse.from(result.recruitment()),
                RecruitmentProfileResponse.from(result.guest()), result.viewerIsHost(), result.participation(),
                result.application() == null ? null : RecruitmentApplicationResponse.from(result.application()));
    }
}
