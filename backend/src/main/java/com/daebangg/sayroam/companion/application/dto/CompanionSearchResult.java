package com.daebangg.sayroam.companion.application.dto;

import com.daebangg.sayroam.companion.domain.AgeRange;
import com.daebangg.sayroam.companion.domain.CompanionMatchingStatus;
import com.daebangg.sayroam.companion.domain.CompanionSearch;
import com.daebangg.sayroam.user.domain.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public record CompanionSearchResult(
        Long id,
        Long destinationId,
        String legacyRegion,
        LocalDate startDate,
        LocalDate endDate,
        Gender preferredGender,
        Integer preferredMinAge,
        Integer preferredMaxAge,
        CompanionSearch.CurrentStatus status,
        String title,
        LocalDateTime updatedAt,
        String introduction,
        boolean showAge,
        boolean showGender,
        Map<String, Integer> travelStyle,
        long matchingRevision,
        CompanionMatchingStatus matchingStatus
) {

    public static CompanionSearchResult from(CompanionSearch search, LocalDate today) {
        AgeRange ageRange = search.getPreferredAgeRange();
        return new CompanionSearchResult(search.getId(), search.getDestinationId(), search.getRegion(),
                search.getPeriod().startDate(), search.getPeriod().endDate(), search.getPreferredGender(),
                ageRange == null ? null : ageRange.minAge(), ageRange == null ? null : ageRange.maxAge(),
                search.currentStatus(today),
                search.getTitle(), search.getUpdatedAt(), search.getIntroduction(), search.isShowAge(), search.isShowGender(),
                search.travelStyleAnswers(), search.getMatchingRevision(),
                search.canMatch(today) ? CompanionMatchingStatus.NOT_REQUESTED : CompanionMatchingStatus.SKIPPED);
    }
}
