package com.daebangg.sayroam.companion.presentation.dto;

import com.daebangg.sayroam.companion.application.dto.CompanionRequestResult;
import com.daebangg.sayroam.companion.domain.CompanionRequest;
import com.daebangg.sayroam.companion.domain.CompanionRequestStatus;
import com.daebangg.sayroam.companion.domain.ExpirationReason;
import com.daebangg.sayroam.user.domain.Gender;
import com.daebangg.sayroam.companion.presentation.dto.CompanionCandidateListResponse.TravelStyleMatchResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Schema(requiredProperties = {"requestId", "searchId", "candidateSearchId", "status", "expirationReason", "direction", "roomId", "candidate"})
public record CompanionRequestResponse(long requestId, long searchId, long candidateSearchId,
                                       CompanionRequestStatus status,
                                       @Schema(description = "만료된 요청의 사유. 그 외에는 null", enumAsRef = true)
                                       @Nullable ExpirationReason expirationReason,
                                       CompanionRequest.Direction direction,
                                       @Schema(description = "수락 시 생성된 채팅방 ID. 확정 취소 후에도 유지됩니다. 수락 전 또는 채팅 연결 전의 과거 요청은 null")
                                       @Nullable Long roomId,
                                       @Nullable RequestCandidate candidate) {
    public static CompanionRequestResponse from(CompanionRequestResult result) {
        return new CompanionRequestResponse(result.requestId(), result.searchId(), result.candidateSearchId(),
                result.status(), result.expirationReason(), result.direction(), result.roomId(),
                result.candidate() == null ? null : RequestCandidate.from(result.candidate()));
    }

    @Schema(requiredProperties = {"title", "introduction", "nickname", "profileImageUrl", "startDate", "endDate",
            "age", "gender", "travelStyleMatch"})
    public record RequestCandidate(@Nullable String title, @Nullable String introduction, String nickname,
                                   @Nullable String profileImageUrl, LocalDate startDate, LocalDate endDate,
                                   @Nullable Integer age,
                                   @Schema(enumAsRef = true) @Nullable Gender gender,
                                   @Nullable TravelStyleMatchResponse travelStyleMatch) {
        private static RequestCandidate from(CompanionRequestResult.CandidateProfile profile) {
            return new RequestCandidate(profile.title(), profile.introduction(), profile.nickname(),
                    profile.profileImageUrl(), profile.startDate(), profile.endDate(), profile.age(), profile.gender(),
                    profile.travelStyleMatch() == null ? null : TravelStyleMatchResponse.from(profile.travelStyleMatch()));
        }
    }
}
