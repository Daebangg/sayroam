package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

public record FindRecruitmentsRequest(
        @Positive @Nullable Long destinationId,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable String keyword,
        @Schema(description = "0부터 시작하는 페이지", defaultValue = "0") @PositiveOrZero @Nullable Integer page,
        @Schema(description = "페이지당 모집글 수", defaultValue = "20") @Positive @Nullable Integer size
) {
    public FindRecruitmentsQuery toQuery() {
        return new FindRecruitmentsQuery(destinationId, startDate, endDate, keyword,
                page == null ? 0 : page, size == null ? 20 : size);
    }
}
