package com.daebangg.sayroam.user.domain;

import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.user.domain.error.UserErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "user_credential")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserCredential extends BaseTimeEntity {
    public static final int MAX_HASH_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, length = MAX_HASH_LENGTH)
    private String passwordHash;

    private LocalDateTime passwordChangedAt;

    UserCredential(User user, String passwordHash) {
        this.user = user;
        this.passwordHash = requirePasswordHash(passwordHash);
    }

    void changePassword(String passwordHash, LocalDateTime changedAt) {
        Objects.requireNonNull(changedAt);
        this.passwordHash = requirePasswordHash(passwordHash);
        this.passwordChangedAt = changedAt;
    }

    private static String requirePasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank() || passwordHash.length() > MAX_HASH_LENGTH) {
            throw new BusinessException(UserErrorCode.USER_PASSWORD_HASH_INVALID);
        }
        return passwordHash;
    }
}
