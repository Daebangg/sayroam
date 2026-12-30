package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.user.domain.Gender;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

// 스타일 생략 시 등록은 프로필을 복사하고, 수정은 해당 글의 기존 값을 유지한다.
public record SaveRecruitmentCommand(
        long destinationId,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        @Nullable Integer preferredMinAge,
        @Nullable Integer preferredMaxAge,
        @Nullable Gender preferredGender,
        String title,
        String description,
        @Nullable Map<String, Integer> travelStyle
) {
}
