package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.user.domain.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(requiredProperties = {"userId", "nickname", "profileImageUrl", "ageDecade", "gender"})
public record RecruitmentProfileResponse(
        long userId,
        String nickname,
        @Schema(types = {"string", "null"}) @Nullable String profileImageUrl,
        @Schema(description = "만 나이 기준 연령대의 시작값 (예: 20대는 20). 생년월일 미등록 시 null", types = {"integer", "null"}, format = "int32") @Nullable Integer ageDecade,
        @Schema(description = "성별. 미등록 시 null", enumAsRef = true) @Nullable Gender gender
) {
    public static RecruitmentProfileResponse from(RecruitmentProfileResult result) {
        return new RecruitmentProfileResponse(result.userId(), result.nickname(), result.profileImageUrl(),
                result.ageDecade(), result.gender());
    }
}
