package com.daebangg.sayroam.recruitment.application.dto;

import org.jspecify.annotations.Nullable;

/** 개인별 대화방과 여행 ID는 조회자가 접근할 수 있는 경우에만 제공한다. */
public record RecruitmentDetailResult(
        RecruitmentSummaryResult recruitment,
        String description,
        Participation participation,
        ChatAccess chatAccess,
        @Nullable Long roomId,
        @Nullable Long tripId
) {
    public enum Participation { NONE, HOST, PENDING, MEMBER, REMOVED }

    public enum ChatAccess {
        CAN_OPEN, EXISTING_ROOM, LOGIN_REQUIRED, OWN_POST, AGE_MISMATCH, GENDER_MISMATCH, UNAVAILABLE
    }
}
