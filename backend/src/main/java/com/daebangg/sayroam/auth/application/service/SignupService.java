package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.port.out.EmailVerificationStore;
import com.daebangg.sayroam.auth.application.port.out.PasswordHasher;
import com.daebangg.sayroam.auth.domain.Password;
import com.daebangg.sayroam.auth.domain.VerificationDigests;
import com.daebangg.sayroam.auth.domain.VerificationProof;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.common.domain.EmailAddress;
import org.springframework.stereotype.Service;

@Service
public class SignupService {
    private final EmailVerificationStore emailVerificationStore;
    private final PasswordHasher passwordHasher;
    private final AccountWriteService accountWriteService;

    public SignupService(EmailVerificationStore emailVerificationStore, PasswordHasher passwordHasher,
                         AccountWriteService accountWriteService) {
        this.emailVerificationStore = emailVerificationStore;
        this.passwordHasher = passwordHasher;
        this.accountWriteService = accountWriteService;
    }

    public long signup(String rawEmail, String password, String nickname, String signupProof) {
        Password validatedPassword = new Password(password);
        VerificationProof validatedProof = VerificationProof.parse(signupProof)
                .orElseThrow(() -> new AuthException(AuthErrorCode.SIGNUP_PROOF_INVALID));
        String email = new EmailAddress(rawEmail).value();
        EmailVerificationStore.ProofConsumption proof = emailVerificationStore.consumeSignupProof(email, VerificationDigests.sha256(validatedProof.value()));
        switch (proof.status()) {
            case EXPIRED -> throw new AuthException(AuthErrorCode.SIGNUP_PROOF_EXPIRED);
            case INVALID -> throw new AuthException(AuthErrorCode.SIGNUP_PROOF_INVALID);
            case ALREADY_USED -> throw new AuthException(AuthErrorCode.SIGNUP_PROOF_ALREADY_USED);
            case CONSUMED -> { }
        }
        // 증명 소비 후 실패하더라도 되살리지 않는다. 재가입 시 새 이메일 인증이 필요하다.
        // DB 커밋 후에는 Redis를 호출하지 않아 정리 실패가 가입 성공을 뒤집지 않도록 한다.
        String passwordHash = passwordHasher.hash(validatedPassword.value());
        return accountWriteService.register(email, nickname, passwordHash, proof.verifiedAt());
    }
}
