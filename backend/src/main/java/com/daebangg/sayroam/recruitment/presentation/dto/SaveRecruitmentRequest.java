package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.user.domain.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

@Schema(requiredProperties = {"destinationId", "startDate", "endDate", "capacity", "title", "description"})
public record SaveRecruitmentRequest(
        @NotNull @Positive Long destinationId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @Schema(description = "방장을 포함한 총인원") @NotNull @Min(Recruitment.MIN_CAPACITY) Integer capacity,
        @PositiveOrZero @Nullable Integer preferredMinAge,
        @PositiveOrZero @Nullable Integer preferredMaxAge,
        @Schema(enumAsRef = true) @Nullable Gender preferredGender,
        @NotBlank String title,
        @NotBlank String description,
        @Schema(description = "문항 코드별 점수. 생략하면 작성 시 프로필을 복사하고 수정 시 모집글의 값을 유지합니다.")
        @Nullable Map<String, Integer> travelStyle
) {
    public SaveRecruitmentCommand toCommand() {
        return new SaveRecruitmentCommand(destinationId, startDate, endDate, capacity, preferredMinAge,
                preferredMaxAge, preferredGender, title, description, travelStyle);
    }
}
