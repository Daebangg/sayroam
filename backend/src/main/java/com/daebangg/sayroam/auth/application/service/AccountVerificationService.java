package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.AccountVerificationProofResult;
import com.daebangg.sayroam.auth.application.dto.AccountVerificationResult;
import com.daebangg.sayroam.auth.application.dto.ConfirmAccountVerificationCommand;
import com.daebangg.sayroam.auth.application.dto.RequestAccountVerificationCommand;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountActionResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult;
import com.daebangg.sayroam.auth.application.port.out.AccountVerificationStore;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.VerificationEmailSender;
import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;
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
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountVerificationService {
    private final AuthQueryRepository authQueryRepository;
    private final AccountVerificationStore accountVerificationStore;
    private final Optional<VerificationEmailSender> verificationEmailSender;
    private final SecureRandom random = new SecureRandom();

    public AccountVerificationService(AuthQueryRepository authQueryRepository, AccountVerificationStore accountVerificationStore,
                                      Optional<VerificationEmailSender> verificationEmailSender) {
        this.authQueryRepository = authQueryRepository;
        this.accountVerificationStore = accountVerificationStore;
        this.verificationEmailSender = verificationEmailSender;
    }

    public AccountVerificationResult request(RequestAccountVerificationCommand command) {
        long userId = command.userId();
        long expectedAuthVersion = command.expectedAuthVersion();
        AccountVerificationPurpose purpose = command.purpose();
        String remoteAddress = command.remoteAddress();
        EmailLanguage language = command.language();
        AccountVerificationStore.Subject subject = subject(userId, expectedAuthVersion, purpose);
        VerificationEmailSender sender = verificationEmailSender.orElseThrow(
                () -> new AuthException(AuthErrorCode.EMAIL_DELIVERY_DISABLED));
        String requestId = UUID.randomUUID().toString();
        String code = VerificationCode.create(random).value();
        Duration retryAfter = accountVerificationStore.reserve(subject, remoteAddress, requestId, codeDigest(subject, requestId, code));
        if (!retryAfter.isZero()) {
            throw new AuthException(AuthErrorCode.EMAIL_RATE_LIMITED, retryAfter);
        }
        try {
            sender.sendAccountVerificationCode(subject.email(), code, purpose, language);
        } catch (AuthException deliveryFailure) {
            try {
                accountVerificationStore.discard(subject, requestId);
            } catch (AuthException cleanupFailure) {
                cleanupFailure.addSuppressed(deliveryFailure);
                throw cleanupFailure;
            }
            throw deliveryFailure;
        }
        AccountVerificationStore.ActiveRequest active = accountVerificationStore.activate(subject, requestId).orElseThrow(
                () -> new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED));
        return new AccountVerificationResult(requestId, purpose, active.expiresInSeconds(), active.resendAfterSeconds());
    }

    public AccountVerificationProofResult confirm(ConfirmAccountVerificationCommand command) {
        long userId = command.userId();
        long expectedAuthVersion = command.expectedAuthVersion();
        AccountVerificationPurpose purpose = command.purpose();
        String requestId = command.requestId();
        String code = new VerificationCode(command.code()).value();
        AccountVerificationStore.Subject subject = subject(userId, expectedAuthVersion, purpose);
        String proof = VerificationProof.create(random).value();
        AccountVerificationStore.ConfirmationResult result = accountVerificationStore.confirm(subject, requestId, codeDigest(subject, requestId, code),
                VerificationDigests.sha256(proof));
        return switch (result.status()) {
            case CONFIRMED -> new AccountVerificationProofResult(proof, purpose, result.proofExpiresInSeconds());
            case EXPIRED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_EXPIRED);
            case SUPERSEDED -> throw new AuthException(AuthErrorCode.EMAIL_REQUEST_SUPERSEDED);
            case INVALID_CODE -> throw new AuthException(AuthErrorCode.EMAIL_CODE_INVALID);
            case ATTEMPTS_EXCEEDED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ATTEMPTS_EXCEEDED);
            case ALREADY_CONFIRMED -> throw new AuthException(AuthErrorCode.EMAIL_CODE_ALREADY_USED);
        };
    }

    /** 후속 민감 작업 서비스용. 목적은 클라이언트 값 대신 해당 작업의 상수로 전달해야 한다. */
    public VerifiedAccountActionResult consumeProof(long userId, long expectedAuthVersion, AccountVerificationPurpose purpose,
                                       String proof) {
        AccountVerificationStore.Subject subject = subject(userId, expectedAuthVersion, purpose);
        VerificationProof validatedProof = VerificationProof.parse(proof)
                .orElseThrow(() -> new AuthException(AuthErrorCode.ACCOUNT_PROOF_INVALID));
        AccountVerificationStore.ProofConsumption result = accountVerificationStore.consumeProof(subject, VerificationDigests.sha256(validatedProof.value()));
        return switch (result.status()) {
            case CONSUMED -> new VerifiedAccountActionResult(subject.email(), subject.authVersion(), result.verifiedAt());
            case EXPIRED -> throw new AuthException(AuthErrorCode.ACCOUNT_PROOF_EXPIRED);
            case INVALID -> throw new AuthException(AuthErrorCode.ACCOUNT_PROOF_INVALID);
            case ALREADY_USED -> throw new AuthException(AuthErrorCode.ACCOUNT_PROOF_ALREADY_USED);
        };
    }

    private AccountVerificationStore.Subject subject(long userId, long expectedAuthVersion,
                                                      AccountVerificationPurpose purpose) {
        Objects.requireNonNull(purpose, "purpose");
        VerifiedAccountResult account = authQueryRepository.findActiveVerifiedAccount(userId).orElseThrow(
                () -> new AuthException(AuthErrorCode.ACCOUNT_VERIFICATION_NOT_ALLOWED));
        if (account.authVersion() != expectedAuthVersion) {
            throw new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED);
        }
        return new AccountVerificationStore.Subject(userId, new EmailAddress(account.email()).value(), purpose,
                account.authVersion());
    }

    private String codeDigest(AccountVerificationStore.Subject subject, String requestId, String code) {
        return VerificationDigests.sha256(subject.userId() + ":" + subject.email() + ":"
                + subject.purpose().name() + ":" + subject.authVersion() + ":" + requestId + ":" + code);
    }

}
