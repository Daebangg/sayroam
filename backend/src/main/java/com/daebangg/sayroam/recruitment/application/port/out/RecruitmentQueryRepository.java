package com.daebangg.sayroam.recruitment.application.port.out;

import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentChatResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.TravelStyleAnswerResult;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecruitmentQueryRepository {
    // 삭제된 글은 제외하고, 채팅방과 여행 ID는 조회자가 접근할 수 있을 때만 반환한다.
    Optional<RecruitmentDetailResult> findDetail(@Nullable Long userId, long recruitmentId, LocalDate today);

    RecruitmentDetailResult.@Nullable Viewer findViewer(long userId, long recruitmentId);

    Optional<RecruitmentChatResult> findChat(long userId, long roomId, LocalDate today);

    Optional<RecruitmentApplicationResult> findApplication(long userId, long applicationId, LocalDate today);

    List<RecruitmentApplicationResult> findReceivedApplications(long hostId, long recruitmentId, LocalDate today);

    List<RecruitmentApplicationResult> findSentApplications(long userId, LocalDate today);

    RecruitmentPageResult findAll(FindRecruitmentsQuery query, LocalDate today);

    RecruitmentPageResult findByHostId(long hostId, FindRecruitmentsQuery query, LocalDate today);

    RecruitmentPageResult findJoined(long userId, FindRecruitmentsQuery query, LocalDate today);

    RecruitmentPageResult findRecommended(long userId, FindRecruitmentsQuery query, LocalDate today);

    // 방장만 수락한 멤버별 1:1 채팅방 ID를 볼 수 있다.
    List<RecruitmentMemberResult> findMembersForHost(long hostId, long recruitmentId);

    // 현재 참여 중인 멤버에게 방장과 멤버의 공개 프로필만 제공한다.
    List<RecruitmentProfileResult> findMemberProfiles(long userId, long recruitmentId);

    // 모집글 작성 시 여행 스타일을 생략하면 프로필에서 문항 코드와 점수를 복사한다.
    List<TravelStyleAnswerResult> findTravelStyleAnswers(long userId);
}
