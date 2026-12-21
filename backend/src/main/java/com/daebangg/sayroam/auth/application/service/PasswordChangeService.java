package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountActionResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.PasswordHasher;
import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;
import com.daebangg.sayroam.auth.domain.Password;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import org.springframework.stereotype.Service;

@Service
public class PasswordChangeService {
    private final AuthQueryRepository authQueryRepository;
    private final PasswordHasher passwordHasher;
    private final AccountVerificationService accountVerificationService;
    private final AccountWriteService accountWriteService;

    public PasswordChangeService(AuthQueryRepository authQueryRepository, PasswordHasher passwordHasher,
                                 AccountVerificationService accountVerificationService, AccountWriteService accountWriteService) {
        this.authQueryRepository = authQueryRepository;
        this.passwordHasher = passwordHasher;
        this.accountVerificationService = accountVerificationService;
        this.accountWriteService = accountWriteService;
    }

    public void change(long userId, long expectedAuthVersion, String accountProof, String newPassword) {
        Password validatedPassword = new Password(newPassword);
        VerifiedAccountResult account = authQueryRepository.findActiveVerifiedAccount(userId).orElseThrow(
                () -> new AuthException(AuthErrorCode.ACCOUNT_VERIFICATION_NOT_ALLOWED));
        if (account.authVersion() != expectedAuthVersion) {
            throw new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED);
        }
        AccountCredentialsResult credentials = authQueryRepository.findActiveCredentials(account.email()).filter(value -> value.userId() == userId)
                .orElseThrow(() -> new AuthException(AuthErrorCode.PASSWORD_CHANGE_NOT_ALLOWED));
        if (credentials.authVersion() != expectedAuthVersion) {
            throw new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED);
        }
        // 해시 생성 실패로 유효한 증명을 잃지 않도록 소비 전에 처리한다.
        String hash = passwordHasher.hash(validatedPassword.value());
        // 작업 목적은 요청에서 받지 않는다. 가입·탈퇴 증명으로 비밀번호를 변경할 수 없다.
        VerifiedAccountActionResult verified = accountVerificationService.consumeProof(userId, expectedAuthVersion,
                AccountVerificationPurpose.PASSWORD_CHANGE, accountProof);
        accountWriteService.change(userId, verified.email(), verified.authVersion(), hash);
        // 이후 Redis 정리 호출을 하지 않는다. DB 커밋 자체가 모든 이전 버전을 차단한다.
    }
}
