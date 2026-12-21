package com.daebangg.sayroam.companion.domain;

import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "companion_request")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanionRequest extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @Column(nullable = false)
    @Getter
    private Long senderId;

    @Column(nullable = false)
    @Getter
    private Long receiverId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_search_id")
    @Getter
    private CompanionSearch senderSearch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "companion_search_id", nullable = false)
    @Getter
    private CompanionSearch receiverSearch;

    // DB가 발신·수신 모집으로부터 계산한다. 과거 단방향 요청은 두 값이 모두 NULL이다.
    @Column(insertable = false, updatable = false)
    private Long firstSearchId;

    @Column(insertable = false, updatable = false)
    private Long secondSearchId;

    @Getter
    @Column(name = "room_id", unique = true)
    private Long roomId;

    @Column(length = 300)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Getter
    private CompanionRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private ExpirationReason expirationReason;

    private LocalDateTime respondedAt;

    @Getter
    private Long cancelledBy;

    @Getter
    private LocalDateTime cancelledAt;

    CompanionRequest(CompanionSearch sender, CompanionSearch receiver) {
        if (sender.getUserId().equals(receiver.getUserId())) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_CANDIDATE_UNAVAILABLE);
        }
        this.senderSearch = sender;
        this.receiverSearch = receiver;
        this.senderId = sender.getUserId();
        this.receiverId = receiver.getUserId();
        this.status = CompanionRequestStatus.PENDING;
    }

    public boolean respond(long userId, Decision decision, @Nullable ExpirationReason reason, LocalDate today,
                           LocalDateTime now) {
        requireReceiver(userId);
        if (decision == null || today == null || now == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        expireIfUnavailable(periodOver(today) ? ExpirationReason.PERIOD_EXPIRED : reason);
        if (status == decision.status || status == CompanionRequestStatus.EXPIRED) return false;
        if (status != CompanionRequestStatus.PENDING) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_REQUEST_ALREADY_ANSWERED);
        }
        if (decision == Decision.ACCEPTED) {
            senderSearch.validateCandidateSearch(today);
            receiverSearch.validateCandidateSearch(today);
        }
        status = decision.status;
        respondedAt = now;
        if (decision == Decision.ACCEPTED) {
            confirmSearches(today);
        }
        return true;
    }

    public boolean cancel(long userId, LocalDate today, LocalDateTime now) {
        direction(userId);
        if (today == null || now == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        // 재시도 시 이미 재개된 모집과 최초 취소 이력을 변경하지 않는다.
        if (status == CompanionRequestStatus.CANCELLED) return false;
        if (status != CompanionRequestStatus.ACCEPTED || senderSearch == null) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_CANCELLATION_UNAVAILABLE);
        }
        if (periodOver(today)) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_PERIOD_ENDED);
        }
        senderSearch.validateCancellation();
        receiverSearch.validateCancellation();

        senderSearch.closeAfterCancellation();
        receiverSearch.closeAfterCancellation();
        status = CompanionRequestStatus.CANCELLED;
        cancelledBy = userId;
        cancelledAt = now;
        return true;
    }

    private void requireReceiver(long userId) {
        if (direction(userId) != Direction.RECEIVED) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
    }

    private void confirmSearches(LocalDate today) {
        ensureAccepted();
        senderSearch.confirm(today);
        receiverSearch.confirm(today);
    }

    public void linkRoom(Long roomId) {
        ensureAccepted();
        if (roomId == null || roomId <= 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (this.roomId != null) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_REQUEST_ALREADY_ANSWERED);
        }
        this.roomId = roomId;
    }

    public void expireIfUnavailable(@Nullable ExpirationReason reason) {
        if (!isPending() || reason == null) return;
        status = CompanionRequestStatus.EXPIRED;
        expirationReason = reason;
    }

    private boolean periodOver(LocalDate today) {
        return senderSearch.isPeriodOver(today) || receiverSearch.isPeriodOver(today);
    }

    public @Nullable ExpirationReason expirationReason(LocalDate today) {
        if (status == CompanionRequestStatus.EXPIRED) {
            return expirationReason == null ? ExpirationReason.UNKNOWN : expirationReason;
        }
        if (!isPending()) return null;
        if (periodOver(today)) return ExpirationReason.PERIOD_EXPIRED;
        if (hasSearchStatus(CompanionSearchStatus.CONFIRMED)) return ExpirationReason.MATCH_CONFIRMED;
        if (hasSearchStatus(CompanionSearchStatus.CLOSED)) return ExpirationReason.RECRUITMENT_CLOSED;
        if (!canMatch(today)) return ExpirationReason.CONDITIONS_CHANGED;
        return null;
    }

    private boolean hasSearchStatus(CompanionSearchStatus expected) {
        return senderSearch.getStatus() == expected || receiverSearch.getStatus() == expected;
    }

    public Direction direction(long userId) {
        if (senderId == userId) return Direction.SENT;
        if (receiverId == userId) return Direction.RECEIVED;
        throw new BusinessException(CompanionSearchErrorCode.COMPANION_REQUEST_NOT_FOUND);
    }

    public long otherMemberId(long userId) {
        return direction(userId) == Direction.SENT ? receiverId : senderId;
    }

    public boolean canMatch(LocalDate today) {
        return senderSearch.canMatch(today) && receiverSearch.canMatch(today);
    }

    public Long matchingDestinationId() {
        return senderSearch.getDestinationId();
    }

    public boolean isPending() {
        return status == CompanionRequestStatus.PENDING;
    }

    public CompanionRequestStatus currentStatus(@Nullable ExpirationReason reason) {
        return isPending() && reason != null ? CompanionRequestStatus.EXPIRED : status;
    }

    private void ensureAccepted() {
        if (status != CompanionRequestStatus.ACCEPTED) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    public enum Direction { SENT, RECEIVED }

    public enum Decision {
        ACCEPTED(CompanionRequestStatus.ACCEPTED), REJECTED(CompanionRequestStatus.REJECTED);

        private final CompanionRequestStatus status;

        Decision(CompanionRequestStatus status) {
            this.status = status;
        }
    }
}
