package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 대화방과 모집글의 연결만 관리한다. 대화방을 나가도 같은 문의자의 연결은 유지된다.
@Entity
@Table(name = "recruitment_chat", uniqueConstraints = @UniqueConstraint(
        name = "uk_recruitment_chat_guest", columnNames = {"recruitment_id", "guest_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecruitmentChat {
    @Getter
    @Id
    private Long roomId;

    @Getter
    @Column(nullable = false, updatable = false)
    private long recruitmentId;

    @Getter
    @Column(nullable = false, updatable = false)
    private long guestId;

    public RecruitmentChat(long roomId, long recruitmentId, long guestId) {
        this.roomId = roomId;
        this.recruitmentId = recruitmentId;
        this.guestId = guestId;
    }

    public void requireGuest(long userId) {
        if (guestId != userId) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
    }
}
