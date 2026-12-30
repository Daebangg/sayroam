package com.daebangg.sayroam.recruitment.application.dto;

/** 모집글 변경으로 취소된 신청과 여행 확정으로 마감된 신청을 구분한다. */
public record RecruitmentApplicationResult(
        long applicationId,
        long recruitmentId,
        long roomId,
        RecruitmentProfileResult applicant,
        Status status
) {
    RecruitmentApplicationResult withStatus(Status status) {
        return new RecruitmentApplicationResult(applicationId, recruitmentId, roomId, applicant, status);
    }

    public enum Status { PENDING, WITHDRAWN, ACCEPTED, REJECTED, CONDITIONS_CHANGED, CLOSED, EXPIRED }
}
