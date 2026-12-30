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
    public RecruitmentChatResult {
        // 확정·만료된 글에서 아직 처리되지 않은 신청을 대기 중으로 표시하지 않는다.
        if (application != null && application.status() == RecruitmentApplicationResult.Status.PENDING) {
            application = switch (recruitment.status()) {
                case CONFIRMED -> application.withStatus(RecruitmentApplicationResult.Status.CLOSED);
                case EXPIRED -> application.withStatus(RecruitmentApplicationResult.Status.EXPIRED);
                default -> application;
            };
        }
    }
}
