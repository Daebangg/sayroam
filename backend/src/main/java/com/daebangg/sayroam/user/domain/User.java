package com.daebangg.sayroam.user.domain;

import com.daebangg.sayroam.common.domain.EmailAddress;
import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.user.domain.error.UserErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// 테이블명 user는 예약어라 users를 쓴다
@Entity
@Table(
        name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email")
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 대표 이메일. 탈퇴 시 NULL로 비워 재가입 시 UNIQUE 충돌을 막는다
    @Getter
    @Column(length = EmailAddress.COLUMN_LENGTH)
    private String email;

    @Getter
    private LocalDateTime emailVerifiedAt;

    @Getter
    @Column(nullable = false, length = Nickname.MAX_LENGTH)
    private String nickname;

    @Getter
    @Column(length = ProfileImageUrl.MAX_LENGTH)
    private String profileImageUrl;

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST, orphanRemoval = true)
    private UserProfileImage profileImage;

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST, orphanRemoval = true)
    private UserCredential credential;

    @OneToMany(mappedBy = "user", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<UserSocialAccount> socialAccounts = new ArrayList<>();

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Getter
    private Integer birthYear;

    @Getter
    private LocalDate birthDate;

    @Getter
    @Column(nullable = false)
    private boolean profileSetupSeen;

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Getter
    private LocalDateTime deletedAt;

    @Getter
    @Column(nullable = false)
    private long authVersion;

    @Builder
    private User(String email, String nickname, String profileImageUrl, Gender gender,
                 Integer birthYear, Role role, LocalDate today) {
        this.email = email == null ? null : new EmailAddress(email).value();
        changeNickname(nickname);
        this.profileImageUrl = profileImageUrl == null ? null : new ProfileImageUrl(profileImageUrl).value();
        this.gender = gender;
        changeBirthYear(birthYear, today);
        this.role = role;
    }

    public static User verifiedEmailMember(String email, String nickname, LocalDateTime emailVerifiedAt) {
        User user = new User(Objects.requireNonNull(email), nickname,
                null, null, null, Role.USER, null);
        user.emailVerifiedAt = Objects.requireNonNull(emailVerifiedAt);
        return user;
    }

    public static User verifiedEmailMember(String email, String nickname, LocalDateTime emailVerifiedAt,
                                           String passwordHash) {
        User user = verifiedEmailMember(email, nickname, emailVerifiedAt);
        user.credential = new UserCredential(user, passwordHash);
        return user;
    }

    public static User verifiedSocialMember(String email, String nickname, String profileImageUrl,
                                            LocalDateTime emailVerifiedAt) {
        User user = verifiedEmailMember(email, nickname, emailVerifiedAt);
        // 공급자의 빈 사진 값은 이미지 미제공을 의미한다.
        if (profileImageUrl != null && !profileImageUrl.isBlank()) {
            user.profileImageUrl = new ProfileImageUrl(profileImageUrl).value();
        }
        return user;
    }

    /** 같은 공급자·계정으로 다시 연결하면 기존 연결을 유지한다. */
    public SocialAccountLinkResult linkSocialAccount(SocialProvider provider, String providerUserId, String providerEmail) {
        for (UserSocialAccount account : socialAccounts) {
            if (account.hasProvider(provider)) {
                if (account.hasSubject(providerUserId)) {
                    return SocialAccountLinkResult.ALREADY_LINKED;
                }
                return SocialAccountLinkResult.PROVIDER_CONFLICT;
            }
        }
        socialAccounts.add(new UserSocialAccount(this, provider, providerUserId, providerEmail));
        return SocialAccountLinkResult.LINKED;
    }

    public boolean allowsAccountChange(String verifiedEmail, long expectedAuthVersion) {
        return isActiveWithAuthVersion(expectedAuthVersion) && emailVerifiedAt != null && email != null
                && email.equals(verifiedEmail);
    }

    public boolean isActiveWithAuthVersion(long expectedAuthVersion) {
        return deletedAt == null && authVersion == expectedAuthVersion;
    }

    public void requireAccountChange(String verifiedEmail, long expectedAuthVersion) {
        if (!allowsAccountChange(verifiedEmail, expectedAuthVersion)) {
            throw new BusinessException(UserErrorCode.USER_ACCOUNT_CHANGE_CONFLICT);
        }
    }

    public void linkVerifiedSocialAccount(long expectedAuthVersion, String verifiedEmail, SocialProvider provider,
                                          String providerUserId, String providerEmail) {
        if (!isActiveWithAuthVersion(expectedAuthVersion) || emailVerifiedAt == null) {
            throw new BusinessException(UserErrorCode.USER_ACCOUNT_CHANGE_CONFLICT);
        }
        if (!Objects.equals(email, verifiedEmail)) {
            throw new BusinessException(UserErrorCode.USER_SOCIAL_ACCOUNT_INVALID);
        }
        if (linkSocialAccount(provider, providerUserId, providerEmail) == SocialAccountLinkResult.PROVIDER_CONFLICT) {
            throw new BusinessException(UserErrorCode.USER_SOCIAL_ACCOUNT_CONFLICT);
        }
    }

    public void changePassword(String verifiedEmail, long expectedAuthVersion, String passwordHash, LocalDateTime changedAt) {
        requireAccountChange(verifiedEmail, expectedAuthVersion);
        if (credential == null) {
            throw new BusinessException(UserErrorCode.USER_PASSWORD_CHANGE_NOT_ALLOWED);
        }
        credential.changePassword(passwordHash, changedAt);
        invalidateLogins();
    }

    public void withdraw(String verifiedEmail, long expectedAuthVersion, LocalDateTime withdrawnAt) {
        requireAccountChange(verifiedEmail, expectedAuthVersion);
        withdraw(withdrawnAt);
    }

    /**
     * 회원 ID는 공유 기록의 참조용으로 남기고 계정 프로필과 권한을 정리한다.
     */
    public void withdraw(LocalDateTime withdrawnAt) {
        Objects.requireNonNull(withdrawnAt, "withdrawnAt");
        if (deletedAt != null) {
            throw new BusinessException(UserErrorCode.USER_ACCOUNT_CHANGE_CONFLICT);
        }
        invalidateLogins();
        deletedAt = withdrawnAt;
        email = null;
        emailVerifiedAt = null;
        nickname = "탈퇴한 회원";
        removeLoginMethods();
        removeProfileImage();
        profileImageUrl = null;
        gender = null;
        birthYear = null;
        birthDate = null;
        role = Role.USER;
    }

    private void removeLoginMethods() {
        // 지연 로딩된 자격 정보를 확인해야 JPA가 고아 엔티티 삭제를 감지한다.
        if (credential != null) {
            credential = null;
        }
        socialAccounts.clear();
    }

    public void changeNickname(String nickname) {
        this.nickname = new Nickname(nickname).value();
    }

    public void changeProfileImageUrl(String profileImageUrl) {
        String requestedUrl = profileImageUrl == null ? null : profileImageUrl.strip();
        if (requestedUrl != null && requestedUrl.startsWith(ProfileImageUrl.UPLOAD_PATH_PREFIX)
                && !requestedUrl.equals(this.profileImageUrl)) {
            throw new BusinessException(UserErrorCode.USER_PROFILE_IMAGE_URL_INVALID);
        }
        String nextUrl = requestedUrl == null ? null : new ProfileImageUrl(requestedUrl).value();
        if (!Objects.equals(this.profileImageUrl, nextUrl)) {
            removeProfileImage();
            this.profileImageUrl = nextUrl;
        }
    }

    public void uploadProfileImage(byte[] content) {
        if (profileImage == null) {
            profileImage = new UserProfileImage(this, content);
        } else {
            profileImage.replace(content);
        }
        profileImageUrl = profileImage.url();
    }

    public void markProfileSetupSeen() {
        profileSetupSeen = true;
    }

    public void changeGender(Gender gender) {
        this.gender = gender;
    }

    public void changeBirthYear(Integer birthYear, LocalDate today) {
        if (birthYear != null && (birthYear <= 0 || birthYear > today.getYear())) {
            throw new BusinessException(UserErrorCode.USER_BIRTH_YEAR_INVALID);
        }
        this.birthYear = birthYear;
        if (birthDate != null && (birthYear == null || birthDate.getYear() != birthYear)) {
            birthDate = null;
        }
    }

    public void changeBirthDate(LocalDate birthDate, LocalDate today) {
        if (birthDate != null && (birthDate.getYear() < 1 || birthDate.isAfter(today))) {
            throw new BusinessException(UserErrorCode.USER_BIRTH_DATE_INVALID);
        }
        this.birthDate = birthDate;
        this.birthYear = birthDate == null ? null : birthDate.getYear();
    }

    private void removeProfileImage() {
        // 지연 로딩된 기존 사진을 확인해야 JPA가 고아 엔티티 삭제를 감지한다.
        if (profileImage != null) {
            profileImage = null;
        }
    }

    private void invalidateLogins() {
        authVersion = Math.incrementExact(authVersion);
    }
}
