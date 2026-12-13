package com.daebangg.sayroam.companion.application.dto;

import com.daebangg.sayroam.companion.domain.CompanionMatchingStatus;
import com.daebangg.sayroam.companion.domain.CompanionSearch;

public record CompanionMatchingStatusResult(
        long searchId,
        long matchingRevision,
        CompanionMatchingStatus status,
        CompanionSearch.CurrentStatus searchStatus
) {
}
