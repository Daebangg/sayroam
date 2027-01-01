package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.user.domain.Gender;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

/** 목록과 상세의 공개 정보. 현재 인원과 정원은 방장을 포함한다. */
public record RecruitmentSummaryResult(
        long recruitmentId,
        String title,
        String descriptionPreview,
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
    private static final int PREVIEW_LENGTH = 120;

    /** 여행을 확정하지 않고 종료일이 지나면 EXPIRED로 표시한다. */
    public enum Status { OPEN, CLOSED, CONFIRMED, EXPIRED }

    public static RecruitmentSummaryResult from(Recruitment post, String destinationName,
                                               RecruitmentProfileResult host, LocalDate today) {
        TravelPeriod period = post.getPeriod();
        return new RecruitmentSummaryResult(post.getId(), post.getTitle(), preview(post.getDescription()),
                post.getDestinationId(), destinationName,
                period.startDate(), period.endDate(), post.getMemberCount(), post.getCapacity(),
                post.getPreferredMinAge(), post.getPreferredMaxAge(), post.getPreferredGender(),
                post.getTravelStyle(), host, status(post, today));
    }

    private static String preview(String description) {
        if (description.codePointCount(0, description.length()) <= PREVIEW_LENGTH) return description;
        return description.substring(0, description.offsetByCodePoints(0, PREVIEW_LENGTH)) + "…";
    }

    private static Status status(Recruitment post, LocalDate today) {
        if (post.getTripId() != null) return Status.CONFIRMED;
        if (post.isExpired(today)) return Status.EXPIRED;
        return post.isRecruiting(today) ? Status.OPEN : Status.CLOSED;
    }
}
