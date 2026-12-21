package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.PasswordResetVerificationResult;
import com.daebangg.sayroam.auth.application.dto.VerificationRequestResult;
import com.daebangg.sayroam.auth.application.port.out.*;
import com.daebangg.sayroam.auth.domain.Password;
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
public class PasswordResetService {
    private final AuthQueryRepository authQueryRepository;
    private final PasswordResetStore passwordResetStore;
    private final Optional<VerificationEmailSender> verificationEmailSender;
    private final PasswordHasher passwordHasher;
    private final AccountWriteService accountWriteService;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(AuthQueryRepository authQueryRepository, PasswordResetStore passwordResetStore,
                                Optional<VerificationEmailSender> verificationEmailSender, PasswordHasher passwordHasher,
                                AccountWriteService accountWriteService) {
        this.authQueryRepository = authQueryRepository;
        this.passwordResetStore = passwordResetStore;
        this.verificationEmailSender = verificationEmailSender;
        this.passwordHasher = passwordHasher;
        this.accountWriteService = accountWriteService;
    }

    public VerificationRequestResult request(String rawEmail, String remoteAddress, EmailLanguage language) {
        VerificationEmailSender sender = verificationEmailSender.orElseThrow(() -> new AuthException(AuthErrorCode.EMAIL_DELIVERY_DISABLED));
        PasswordResetStore.Subject subject = subject(rawEmail);
        String requestId = UUID.randomUUID().toString();
        String code = VerificationCode.create(random).value();
        Duration retryAfter = passwordResetStore.reserve(subject, remoteAddress, requestId, codeDigest(subject, requestId, code));
        if (!retryAfter.isZero()) throw new AuthException(AuthErrorCode.EMAIL_RATE_LIMITED, retryAfter);
        try {
            // 같은 SMTP·오류 경로를 거쳐 계정 유무·비밀번호 등록 여부의 조기 반환을 없앤다.
            sender.sendPasswordResetCode(subject.email(), code, language);
        } catch (AuthException deliveryFailure) {
            try {
                passwordResetStore.discard(subject, requestId);
            } catch (AuthException cleanupFailure) {
                cleanupFailure.addSuppressed(deliveryFailure);
                throw cleanupFailure;
            }
            throw deliveryFailure;
        }
        PasswordResetStore.ActiveRequest active = passwordResetStore.activate(subject, requestId).orElseThrow(() -> new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED));
        return new VerificationRequestResult(requestId, active.expiresInSeconds(), active.resendAfterSeconds());
    }

    public PasswordResetVerificationResult confirm(String rawEmail, String requestId, String code) {
        code = new VerificationCode(code).value();
        PasswordResetStore.Subject subject = subject(rawEmail);
        String proof = VerificationProof.create(random).value();
        PasswordResetStore.ConfirmationResult result = passwordResetStore.confirm(subject, requestId, codeDigest(subject, requestId, code), VerificationDigests.sha256(proof));
        return switch (result.status()) {
            case CONFIRMED -> new PasswordResetVerificationResult(proof, result.proofExpiresInSeconds());
            case EXPIRED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_EXPIRED);
            case SUPERSEDED -> throw new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED);
            case INVALID_CODE -> throw new AuthException(AuthErrorCode.EMAIL_CODE_INVALID);
            case ATTEMPTS_EXCEEDED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ATTEMPTS_EXCEEDED);
            case ALREADY_CONFIRMED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ALREADY_USED);
        };
    }

    public void reset(String rawEmail, String resetProof, String newPassword) {
        Password validatedPassword = new Password(newPassword);
        VerificationProof validatedProof = VerificationProof.parse(resetProof)
                .orElseThrow(() -> new AuthException(AuthErrorCode.PASSWORD_RESET_PROOF_INVALID));
        PasswordResetStore.Subject subject = subject(rawEmail);
        // 해시 실패로 증명이 소비되지 않게 하며 비밀번호 미등록 계정도 같은 해싱 경로를 거친다.
        String hash = passwordHasher.hash(validatedPassword.value());
        switch (passwordResetStore.consumeProof(subject, VerificationDigests.sha256(validatedProof.value()))) {
            case EXPIRED -> throw new AuthException(AuthErrorCode.PASSWORD_RESET_PROOF_EXPIRED);
            case INVALID -> throw new AuthException(AuthErrorCode.PASSWORD_RESET_PROOF_INVALID);
            case ALREADY_USED -> throw new AuthException(AuthErrorCode.PASSWORD_RESET_PROOF_ALREADY_USED);
            case CONSUMED -> { }
        }
        // 소셜 전용·미가입·탈퇴·미인증 계정에는 비밀번호를 생성하지 않는다.
        if (subject.userId() == 0) throw new AuthException(AuthErrorCode.PASSWORD_RESET_PROOF_INVALID);
        try {
            accountWriteService.change(subject.userId(), subject.email(), subject.authVersion(), hash);
        } catch (AuthException exception) {
            throw switch (exception.getErrorCode()) {
                case PASSWORD_CHANGE_NOT_ALLOWED, PASSWORD_CHANGE_CONFLICT -> new AuthException(AuthErrorCode.PASSWORD_RESET_CONFLICT, exception);
                case PASSWORD_CHANGE_UNAVAILABLE -> new AuthException(AuthErrorCode.PASSWORD_RESET_UNAVAILABLE, exception);
                default -> exception;
            };
        }
        // 기존 DB 트랜잭션이 비밀번호·변경 시각·authVersion을 함께 커밋해 모든 이전 로그인을 차단한다.
    }

    private PasswordResetStore.Subject subject(String rawEmail) {
        String email = new EmailAddress(rawEmail).value();
        return authQueryRepository.findActiveCredentials(email)
                .map(account -> new PasswordResetStore.Subject(account.userId(), email, account.authVersion()))
                .orElseGet(() -> new PasswordResetStore.Subject(0, email, 0));
    }

    private String codeDigest(PasswordResetStore.Subject subject, String requestId, String code) {
        return VerificationDigests.sha256(subject.userId() + ":" + subject.email() + ":PASSWORD_RESET:"
                + subject.authVersion() + ":" + requestId + ":" + code);
    }

}
