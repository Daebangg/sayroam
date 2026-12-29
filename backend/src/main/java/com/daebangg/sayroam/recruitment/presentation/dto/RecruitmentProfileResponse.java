package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(requiredProperties = {"userId", "nickname", "profileImageUrl"})
public record RecruitmentProfileResponse(
        long userId,
        String nickname,
        @Schema(types = {"string", "null"}) @Nullable String profileImageUrl
) {
    public static RecruitmentProfileResponse from(RecruitmentProfileResult result) {
        return new RecruitmentProfileResponse(result.userId(), result.nickname(), result.profileImageUrl());
    }
}
