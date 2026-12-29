package com.daebangg.sayroam.recruitment.application.dto;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

/** 전체·추천·내 모집·참여 중인 모집에 공통으로 사용하는 필터와 0부터 시작하는 페이지 조건. */
public record FindRecruitmentsQuery(
        @Nullable Long destinationId,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable String keyword,
        int page,
        int size
) {
}
