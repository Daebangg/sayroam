package com.daebangg.sayroam.recruitment.application.dto;

import org.jspecify.annotations.Nullable;

/** 신청 전에는 application이 비어 있다. 참여 상태는 문의자를 기준으로 표시한다. */
public record RecruitmentChatResult(
        long roomId,
        RecruitmentSummaryResult recruitment,
        RecruitmentProfileResult guest,
        boolean viewerIsHost,
        RecruitmentDetailResult.Participation participation,
        @Nullable RecruitmentApplicationResult application
) {
}
