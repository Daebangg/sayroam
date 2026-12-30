package com.daebangg.sayroam.recruitment.application.service;

import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import org.jspecify.annotations.Nullable;

import java.util.List;

public abstract class RecruitmentService {

    // 모집글 관리
    public abstract RecruitmentDetailResult create(long userId, SaveRecruitmentCommand command);

    public abstract RecruitmentDetailResult update(long userId, long recruitmentId, SaveRecruitmentCommand command);

    public abstract void delete(long userId, long recruitmentId);

    /** 여행을 확정하고 생성된 여행 ID를 반환한다. */
    public abstract long confirm(long userId, long recruitmentId);

    // 모집 멤버 관리
    /** 방장이 신청을 수락한 회원을 모집 멤버로 추가한다. */
    public abstract void addMember(long userId, long recruitmentId, long memberUserId);

    /** 방장이 내보낸 회원은 같은 글에 다시 신청할 수 없다. */
    public abstract void removeMember(long userId, long recruitmentId, long memberUserId);

    /** 본인이 참여를 취소하면 같은 글에 다시 신청할 수 있다. */
    public abstract void leave(long userId, long recruitmentId);

    // 멤버 조회
    /** 방장에게만 멤버별 1:1 채팅방 ID를 포함한 명단을 제공한다. */
    public abstract List<RecruitmentMemberResult> findMembersForHost(long userId, long recruitmentId);

    /** 참여 멤버에게 방장과 동행의 공개 프로필을 제공한다. */
    public abstract List<RecruitmentProfileResult> findMemberProfiles(long userId, long recruitmentId);

    // 모집글 조회
    public abstract RecruitmentDetailResult find(@Nullable Long userId, long recruitmentId);

    public abstract RecruitmentPageResult findAll(FindRecruitmentsQuery query);

    public abstract RecruitmentPageResult findMine(long userId, FindRecruitmentsQuery query);

    public abstract RecruitmentPageResult findJoined(long userId, FindRecruitmentsQuery query);

    public abstract RecruitmentPageResult findRecommended(long userId, FindRecruitmentsQuery query);
}
