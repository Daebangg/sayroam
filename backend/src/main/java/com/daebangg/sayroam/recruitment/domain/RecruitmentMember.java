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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

// 같은 모집글과 회원의 조합은 하나의 멤버로 유지한다.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_recruitment_member", columnNames = {"recruitment_id", "user_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecruitmentMember extends BaseTimeEntity {
    public enum Status { JOINED, LEFT, REMOVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruitment_id", nullable = false, updatable = false)
    private Recruitment recruitment;

    @Getter
    @Column(nullable = false, updatable = false)
    private long userId;

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private RecruitmentMember(Recruitment recruitment, long userId) {
        this.recruitment = recruitment;
        this.userId = userId;
        status = Status.JOINED;
    }

    /** 해당 모집글과 회원의 참여 이력이 없을 때만 existing에 null을 전달한다. */
    public static RecruitmentMember join(Recruitment recruitment, long hostId, long userId,
                                         @Nullable RecruitmentMember existing, LocalDate today) {
        if (recruitment == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        recruitment.requireHost(hostId);
        if (existing != null) {
            existing.requireJoinable(recruitment, userId);
        }
        recruitment.reserveSeat(userId, today);
        if (existing == null) {
            return new RecruitmentMember(recruitment, userId);
        }
        existing.status = Status.JOINED;
        return existing;
    }

    private void requireJoinable(Recruitment recruitment, long userId) {
        if (this.recruitment != recruitment || this.userId != userId) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (status == Status.REMOVED) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_REMOVED);
        }
        if (status == Status.JOINED) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_ALREADY_JOINED);
        }
    }

    public Long getRecruitmentId() {
        return recruitment.getId();
    }

    public void requireJoined(long userId) {
        if (this.userId != userId || status != Status.JOINED) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
    }

    public void leave(long userId, LocalDate today) {
        requireJoined(userId);
        recruitment.releaseSeat(today);
        status = Status.LEFT;
    }

    public void remove(long hostId, LocalDate today) {
        recruitment.requireHost(hostId);
        if (status != Status.JOINED) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_NOT_FOUND);
        }
        recruitment.releaseSeat(today);
        status = Status.REMOVED;
    }
}
