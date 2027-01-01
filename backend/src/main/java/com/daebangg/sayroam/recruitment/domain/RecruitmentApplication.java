package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecruitmentApplication extends BaseTimeEntity {
    public enum Decision { ACCEPTED, REJECTED }

    public enum Status {
        PENDING, WITHDRAWN, ACCEPTED, REJECTED, CONDITIONS_CHANGED, CLOSED, EXPIRED;

        public Status effective(boolean confirmed, boolean expired) {
            if (this != PENDING) return this;
            if (confirmed) return CLOSED;
            return expired ? EXPIRED : PENDING;
        }
    }

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false, updatable = false)
    private RecruitmentChat chat;

    @Column(name = "message_id", updatable = false)
    private @Nullable Long messageId;

    @Column(name = "outcome_message_id")
    private @Nullable Long outcomeMessageId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private RecruitmentApplication(RecruitmentChat chat) {
        this.chat = chat;
        status = Status.PENDING;
    }

    public static RecruitmentApplication apply(long userId, Recruitment post, RecruitmentChat chat,
                                               RecruitmentMember.@Nullable Status memberStatus,
                                               boolean pending, LocalDate today) {
        chat.requireGuest(userId);
        if (post.getHostId() == userId || chat.getRecruitmentId() != post.getId()) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
        if (memberStatus == RecruitmentMember.Status.REMOVED) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_REMOVED);
        }
        if (memberStatus == RecruitmentMember.Status.JOINED) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_ALREADY_JOINED);
        }
        if (pending) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_APPLICATION_PENDING);
        }
        post.ensureRecruiting(today);
        return new RecruitmentApplication(chat);
    }

    public void attachMessage(long messageId) {
        if (this.messageId != null || status != Status.PENDING) {
            throw new IllegalStateException("신청 메시지는 최초 신청 시 한 번만 연결할 수 있습니다.");
        }
        this.messageId = messageId;
    }

    public void attachOutcomeMessage(long messageId) {
        if (outcomeMessageId != null || (status != Status.WITHDRAWN && status != Status.ACCEPTED && status != Status.REJECTED)) {
            throw new IllegalStateException("신청을 처리한 뒤 결과 메시지를 한 번만 연결할 수 있습니다.");
        }
        outcomeMessageId = messageId;
    }

    public void withdraw(long userId, Recruitment post, LocalDate today) {
        if (chat.getGuestId() != userId) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_APPLICATION_NOT_FOUND);
        }
        requirePending(post, today);
        status = Status.WITHDRAWN;
    }

    public boolean respond(long userId, Recruitment post, Decision decision, LocalDate today) {
        post.requireHost(userId);
        requirePending(post, today);
        if (decision == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (decision == Decision.ACCEPTED) {
            post.ensureRecruiting(today);
            status = Status.ACCEPTED;
            return true;
        }
        status = Status.REJECTED;
        return false;
    }

    private void requirePending(Recruitment post, LocalDate today) {
        post.ensureVisible();
        if (chat.getRecruitmentId() != post.getId()) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_APPLICATION_NOT_FOUND);
        }
        if (status.effective(post.getTripId() != null, post.isExpired(today)) != Status.PENDING) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_APPLICATION_NOT_PENDING);
        }
    }

    public void cancelForPlanChange() {
        if (status == Status.PENDING) status = Status.CONDITIONS_CHANGED;
    }

    public void close() {
        if (status == Status.PENDING) status = Status.CLOSED;
    }

    public long getApplicantId() {
        return chat.getGuestId();
    }
}
