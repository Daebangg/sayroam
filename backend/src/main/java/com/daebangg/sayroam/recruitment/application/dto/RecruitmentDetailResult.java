package com.daebangg.sayroam.recruitment.application.dto;

import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.user.domain.Gender;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

/** 개인별 대화방과 여행 ID는 조회자가 접근할 수 있는 경우에만 제공한다. */
public record RecruitmentDetailResult(
        RecruitmentSummaryResult recruitment,
        String description,
        Participation participation,
        ChatAccess chatAccess,
        @Nullable Long roomId,
        @Nullable Long tripId
) {
    public enum Participation { NONE, HOST, PENDING, MEMBER, REMOVED }

    public enum ChatAccess {
        CAN_OPEN, EXISTING_ROOM, LOGIN_REQUIRED, OWN_POST, AGE_MISMATCH, GENDER_MISMATCH, UNAVAILABLE
    }

    public static RecruitmentDetailResult from(Recruitment post, RecruitmentSummaryResult summary,
                                               @Nullable Viewer viewer, LocalDate today) {
        if (viewer == null) {
            return new RecruitmentDetailResult(summary, post.getDescription(), Participation.NONE,
                    ChatAccess.LOGIN_REQUIRED, null, null);
        }
        Participation participation = viewer.participation(post, today);
        ChatAccess access = viewer.chatAccess(post, today);
        return new RecruitmentDetailResult(summary, post.getDescription(), participation, access,
                access == ChatAccess.EXISTING_ROOM ? viewer.roomId() : null, viewer.tripId());
    }

    public record Viewer(long userId, @Nullable LocalDate birthDate, @Nullable Gender gender,
                         RecruitmentMember.@Nullable Status memberStatus, boolean pending, boolean kicked,
                         @Nullable Long roomId, @Nullable Long tripId) {
        private Participation participation(Recruitment post, LocalDate today) {
            if (userId == post.getHostId()) return Participation.HOST;
            if (memberStatus == RecruitmentMember.Status.JOINED) return Participation.MEMBER;
            if (memberStatus == RecruitmentMember.Status.REMOVED) return Participation.REMOVED;
            if (pending && post.getTripId() == null && !post.isExpired(today)) return Participation.PENDING;
            return Participation.NONE;
        }

        public boolean isChatBlocked() {
            return kicked || memberStatus == RecruitmentMember.Status.REMOVED;
        }

        public ChatAccess chatAccess(Recruitment post, LocalDate today) {
            if (userId == post.getHostId()) return ChatAccess.OWN_POST;
            if (isChatBlocked()) return ChatAccess.UNAVAILABLE;
            if (roomId != null) return ChatAccess.EXISTING_ROOM;
            if (!post.isRecruiting(today)) return ChatAccess.UNAVAILABLE;
            if (!post.matchesAge(birthDate, today)) return ChatAccess.AGE_MISMATCH;
            if (!post.matchesGender(gender)) return ChatAccess.GENDER_MISMATCH;
            return ChatAccess.CAN_OPEN;
        }
    }
}
