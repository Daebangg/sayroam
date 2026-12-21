package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.EmailVerificationResult;
import com.daebangg.sayroam.auth.application.dto.VerificationRequestResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.EmailVerificationStore;
import com.daebangg.sayroam.auth.application.port.out.VerificationEmailSender;
import com.daebangg.sayroam.auth.domain.VerificationCode;
import com.daebangg.sayroam.auth.domain.VerificationDigests;
import com.daebangg.sayroam.auth.domain.VerificationProof;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.common.domain.EmailAddress;
import com.daebangg.sayroam.global.mail.EmailLanguage;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
public class EmailVerificationService {
    private final EmailVerificationStore emailVerificationStore;
    private final Optional<VerificationEmailSender> verificationEmailSender;
    private final AuthQueryRepository authQueryRepository;
    private final SecureRandom random = new SecureRandom();

    public EmailVerificationService(EmailVerificationStore emailVerificationStore, Optional<VerificationEmailSender> verificationEmailSender, AuthQueryRepository authQueryRepository) {
        this.emailVerificationStore = emailVerificationStore;
        this.verificationEmailSender = verificationEmailSender;
        this.authQueryRepository = authQueryRepository;
    }

    public VerificationRequestResult request(String rawEmail, String remoteAddress, EmailLanguage language) {
        // 기능이 꺼져 있으면 Redis 예약·제한 소비 전에 실패한다.
        VerificationEmailSender sender = verificationEmailSender.orElseThrow(
                () -> new AuthException(AuthErrorCode.EMAIL_DELIVERY_DISABLED));
        String email = new EmailAddress(rawEmail).value();
        if (authQueryRepository.emailExists(email)) throw new AuthException(AuthErrorCode.EMAIL_ALREADY_REGISTERED);
        String requestId = UUID.randomUUID().toString();
        String code = VerificationCode.create(random).value();
        String digest = VerificationDigests.sha256(requestId + ":" + code);
        Duration retryAfter = emailVerificationStore.reserve(email, remoteAddress, requestId, digest);
        if (!retryAfter.isZero()) {
            throw new AuthException(AuthErrorCode.EMAIL_RATE_LIMITED, retryAfter);
        }
        try {
            sender.sendVerificationCode(email, code, language);
        } catch (AuthException deliveryFailure) {
            try {
                emailVerificationStore.discard(email, requestId);
            } catch (AuthException cleanupFailure) {
                // 정리 실패를 우선 전파하되 SMTP 원인도 내부 진단을 위해 보존한다.
                cleanupFailure.addSuppressed(deliveryFailure);
                throw cleanupFailure;
            }
            throw deliveryFailure;
        }
        EmailVerificationStore.ActiveRequest active = emailVerificationStore.activate(email, requestId).orElseThrow(
                () -> new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED));
        return new VerificationRequestResult(requestId, active.expiresInSeconds(), active.resendAfterSeconds());
    }

    public EmailVerificationResult confirm(String rawEmail, String requestId, String code) {
        code = new VerificationCode(code).value();
        String email = new EmailAddress(rawEmail).value();
        String signupProof = VerificationProof.create(random).value();
        EmailVerificationStore.ConfirmationResult result = emailVerificationStore.confirm(email, requestId, VerificationDigests.sha256(requestId + ":" + code),
                VerificationDigests.sha256(signupProof));
        return switch (result.status()) {
            case CONFIRMED -> new EmailVerificationResult(signupProof, result.proofExpiresInSeconds());
            case EXPIRED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_EXPIRED);
            case SUPERSEDED -> throw new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED);
            case INVALID_CODE -> throw new AuthException(AuthErrorCode.EMAIL_CODE_INVALID);
            case ATTEMPTS_EXCEEDED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ATTEMPTS_EXCEEDED);
            case ALREADY_CONFIRMED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ALREADY_USED);
        };
    }

}
