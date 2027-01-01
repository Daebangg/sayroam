package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import org.jspecify.annotations.Nullable;

/** 모집글 변경으로 취소된 신청과 여행 확정으로 마감된 신청을 구분한다. */
public record RecruitmentApplicationResult(
        long applicationId,
        long recruitmentId,
        long roomId,
        @Nullable Long messageId,
        @Nullable Long outcomeMessageId,
        RecruitmentProfileResult applicant,
        RecruitmentApplication.Status status
) {
    public RecruitmentApplicationResult effective(boolean confirmed, boolean expired) {
        RecruitmentApplication.Status current = status.effective(confirmed, expired);
        return current == status ? this : new RecruitmentApplicationResult(
                applicationId, recruitmentId, roomId, messageId, outcomeMessageId, applicant, current);
    }
}
