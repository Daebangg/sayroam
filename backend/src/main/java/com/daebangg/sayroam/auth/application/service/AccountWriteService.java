package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.SocialAccountResult;
import com.daebangg.sayroam.auth.application.dto.SocialIdentity;
import com.daebangg.sayroam.auth.application.port.out.AccountPersistenceFailures;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.common.domain.EmailAddress;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.logging.SafeLog;
import com.daebangg.sayroam.notification.application.dto.CreateNotificationCommand;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.travelstyle.application.service.TravelStyleService;
import com.daebangg.sayroam.user.application.dto.LinkSocialAccountCommand;
import com.daebangg.sayroam.user.application.dto.RegisterSocialUserCommand;
import com.daebangg.sayroam.user.application.dto.UserAccountResult;
import com.daebangg.sayroam.user.application.service.UserService;
import com.daebangg.sayroam.user.domain.error.UserErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.function.Supplier;

@Slf4j
@Service
public class AccountWriteService {
    private final UserService userService;
    private final TravelStyleService travelStyleService;
    private final NotificationService notificationService;
    private final RoomService roomService;
    private final AccountPersistenceFailures accountPersistenceFailures;
    private final TransactionTemplate transactionTemplate;

    public AccountWriteService(UserService userService, TravelStyleService travelStyleService,
                               NotificationService notificationService, RoomService roomService,
                               AccountPersistenceFailures accountPersistenceFailures, PlatformTransactionManager transactionManager) {
        this.userService = userService;
        this.travelStyleService = travelStyleService;
        this.notificationService = notificationService;
        this.roomService = roomService;
        this.accountPersistenceFailures = accountPersistenceFailures;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public long register(String email, String nickname, String passwordHash, Instant emailVerifiedAt) {
        UserAccountResult account = write(AuthErrorCode.SIGNUP_UNAVAILABLE, AuthErrorCode.AUTHENTICATION_REVOKED,
                () -> userService.registerEmailAccount(email, nickname, passwordHash,
                        LocalDateTime.ofInstant(emailVerifiedAt, ZoneOffset.UTC)));
        createWelcomeNotification(account.userId());
        return account.userId();
    }

    public SocialAccountResult registerSocial(SocialIdentity identity, String email, String nickname, Instant verifiedAt) {
        UserAccountResult account = write(AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE, AuthErrorCode.AUTHENTICATION_REVOKED,
                () -> userService.registerSocialAccount(new RegisterSocialUserCommand(email, nickname, identity.profileImageUrl(),
                        LocalDateTime.ofInstant(verifiedAt, ZoneOffset.UTC), identity.provider(), identity.providerUserId(), identity.email())));
        createWelcomeNotification(account.userId());
        return new SocialAccountResult(account.userId(), account.authVersion());
    }

    public SocialAccountResult linkVerifiedEmail(SocialAccountResult account, SocialIdentity identity) {
        UserAccountResult linked = write(AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE, AuthErrorCode.AUTHENTICATION_REVOKED, () -> {
            if (!identity.emailVerified() || !EmailAddress.isValid(identity.email())) {
                throw new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID);
            }
            return userService.linkSocialAccount(account.userId(), account.authVersion(), new LinkSocialAccountCommand(
                    new EmailAddress(identity.email()).value(), identity.provider(), identity.providerUserId(), identity.email()));
        });
        return new SocialAccountResult(linked.userId(), linked.authVersion());
    }

    public void change(long userId, String verifiedEmail, long expectedAuthVersion, String passwordHash) {
        write(AuthErrorCode.PASSWORD_CHANGE_UNAVAILABLE, AuthErrorCode.PASSWORD_CHANGE_CONFLICT, () -> {
            userService.changePassword(userId, verifiedEmail, expectedAuthVersion, passwordHash);
            return null;
        });
    }

    public void delete(long userId, String verifiedEmail, long expectedAuthVersion) {
        write(AuthErrorCode.ACCOUNT_DELETION_UNAVAILABLE, AuthErrorCode.ACCOUNT_DELETION_CONFLICT, () -> {
            userService.lockAccountForChange(userId, verifiedEmail, expectedAuthVersion);
            travelStyleService.deleteForUser(userId);
            notificationService.deleteForUser(userId);
            roomService.leaveAll(userId);
            userService.withdrawAccount(userId, verifiedEmail, expectedAuthVersion);
            return null;
        });
    }

    private <T> T write(AuthErrorCode unavailable, AuthErrorCode conflict, Supplier<T> action) {
        try {
            // 증명 소비·해시·토큰 발급과 DB 쓰기 범위를 나누고 커밋 오류까지 변환한다.
            return transactionTemplate.execute(status -> action.get());
        } catch (BusinessException exception) {
            if (!(exception.getErrorCode() instanceof UserErrorCode userErrorCode)) {
                throw exception;
            }
            AuthErrorCode errorCode = switch (userErrorCode) {
                case USER_EMAIL_ALREADY_REGISTERED -> AuthErrorCode.EMAIL_ALREADY_REGISTERED;
                case USER_SOCIAL_ACCOUNT_CONFLICT -> AuthErrorCode.SOCIAL_ACCOUNT_CONFLICT;
                case USER_SOCIAL_ACCOUNT_INVALID -> AuthErrorCode.SOCIAL_AUTH_INVALID;
                case USER_ACCOUNT_NOT_FOUND, USER_ACCOUNT_CHANGE_CONFLICT -> conflict;
                case USER_PASSWORD_CHANGE_NOT_ALLOWED -> AuthErrorCode.PASSWORD_CHANGE_NOT_ALLOWED;
                default -> null;
            };
            if (errorCode == null) {
                throw exception;
            }
            throw new AuthException(errorCode, exception);
        } catch (RuntimeException exception) {
            if (!accountPersistenceFailures.isUnavailable(exception)) {
                throw exception;
            }
            SafeLog.atWarn(log, exception).addKeyValue("event", "account_write_failed")
                    .addKeyValue("errorCode", unavailable.getCode()).log("Account write failed");
            throw new AuthException(unavailable, exception);
        }
    }

    private void createWelcomeNotification(long userId) {
        try {
            // 회원가입 커밋 후 별도 트랜잭션에서 시도하며 알림 실패가 가입 결과를 바꾸지 않게 한다.
            transactionTemplate.executeWithoutResult(status -> notificationService.create(new CreateNotificationCommand(
                    userId, NotificationType.WELCOME, null, null, "account-signup:" + userId,
                    "Welcome to SayRoam! Your next adventure starts here.")));
        } catch (RuntimeException exception) {
            SafeLog.atWarn(log, exception).addKeyValue("event", "welcome_notification_failed")
                    .addKeyValue("userId", userId).log("Welcome notification creation failed");
        }
    }
}
