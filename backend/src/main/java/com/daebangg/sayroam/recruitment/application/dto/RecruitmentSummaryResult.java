package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.user.domain.Gender;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

/** 목록과 상세의 공개 정보. 현재 인원과 정원은 방장을 포함한다. */
public record RecruitmentSummaryResult(
        long recruitmentId,
        String title,
        long destinationId,
        String destinationName,
        LocalDate startDate,
        LocalDate endDate,
        int memberCount,
        int capacity,
        @Nullable Integer preferredMinAge,
        @Nullable Integer preferredMaxAge,
        @Nullable Gender preferredGender,
        Map<String, Integer> travelStyle,
        RecruitmentProfileResult host,
        Status status
) {
    /** 여행을 확정하지 않고 종료일이 지나면 EXPIRED로 표시한다. */
    public enum Status { OPEN, CLOSED, CONFIRMED, EXPIRED }
}
