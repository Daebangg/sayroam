package com.daebangg.sayroam.recruitment.presentation.dto;

import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import java.util.List;

@Schema(requiredProperties = {"members"})
public record RecruitmentMemberListResponse(List<RecruitmentMemberResponse> members) {
    public static RecruitmentMemberListResponse from(List<RecruitmentMemberResult> results) {
        return new RecruitmentMemberListResponse(results.stream().map(RecruitmentMemberResponse::from).toList());
    }

    @Schema(requiredProperties = {"member", "roomId"})
    public record RecruitmentMemberResponse(
            RecruitmentProfileResponse member,
            @Schema(description = "방장이 접근할 수 있는 1:1 채팅방 ID", types = {"integer", "null"}, format = "int64")
            @Nullable Long roomId
    ) {
        static RecruitmentMemberResponse from(RecruitmentMemberResult result) {
            return new RecruitmentMemberResponse(RecruitmentProfileResponse.from(result.member()), result.roomId());
        }
    }
}
