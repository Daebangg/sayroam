package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentSummaryResult;
import com.daebangg.sayroam.user.domain.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

@Schema(requiredProperties = {"recruitmentId", "title", "descriptionPreview", "destinationId", "destinationName", "startDate", "endDate",
        "memberCount", "capacity", "preferredMinAge", "preferredMaxAge", "preferredGender", "travelStyle", "host", "status"})
public record RecruitmentSummaryResponse(
        long recruitmentId,
        String title,
        @Schema(description = "본문 앞 120자까지의 미리보기") String descriptionPreview,
        long destinationId,
        String destinationName,
        LocalDate startDate,
        LocalDate endDate,
        @Schema(description = "방장 포함 현재 인원") int memberCount,
        @Schema(description = "방장 포함 정원") int capacity,
        @Schema(types = {"integer", "null"}, format = "int32") @Nullable Integer preferredMinAge,
        @Schema(types = {"integer", "null"}, format = "int32") @Nullable Integer preferredMaxAge,
        @Schema(enumAsRef = true) @Nullable Gender preferredGender,
        Map<String, Integer> travelStyle,
        RecruitmentProfileResponse host,
        @Schema(description = "미확정 모집은 여행 종료일 다음 날부터 EXPIRED로 표시합니다.")
        RecruitmentSummaryResult.Status status
) {
    public static RecruitmentSummaryResponse from(RecruitmentSummaryResult result) {
        return new RecruitmentSummaryResponse(result.recruitmentId(), result.title(), result.descriptionPreview(),
                result.destinationId(), result.destinationName(), result.startDate(), result.endDate(),
                result.memberCount(), result.capacity(), result.preferredMinAge(), result.preferredMaxAge(), result.preferredGender(), result.travelStyle(),
                RecruitmentProfileResponse.from(result.host()), result.status());
    }
}
