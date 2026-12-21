package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult;
import com.daebangg.sayroam.auth.application.dto.TokenPairResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.LoginAttemptStore;
import com.daebangg.sayroam.auth.application.port.out.PasswordHasher;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.common.domain.EmailAddress;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LoginService {
    private final AuthQueryRepository authQueryRepository;
    private final PasswordHasher passwordHasher;
    private final LoginTokenService loginTokenService;
    private final LoginAttemptStore loginAttemptStore;

    public LoginService(AuthQueryRepository authQueryRepository, PasswordHasher passwordHasher, LoginTokenService loginTokenService, LoginAttemptStore loginAttemptStore) {
        this.authQueryRepository = authQueryRepository;
        this.passwordHasher = passwordHasher;
        this.loginTokenService = loginTokenService;
        this.loginAttemptStore = loginAttemptStore;
    }

    public TokenPairResult login(String email, String password, String remoteAddress, boolean rememberMe) {
        String normalized = new EmailAddress(email).value();
        requireAllowed(normalized, remoteAddress, LoginAttemptStore.Outcome.CHECK);
        Optional<AccountCredentialsResult> account = authQueryRepository.findActiveCredentials(normalized);
        boolean matches = passwordHasher.matches(password, account.map(AccountCredentialsResult::passwordHash).orElse(null));
        if (account.isEmpty() || !matches) {
            LoginAttemptStore.Evaluation failed = requireAllowed(normalized, remoteAddress, LoginAttemptStore.Outcome.FAILURE);
            throw new AuthException(AuthErrorCode.INVALID_CREDENTIALS, failed.remainingAttempts());
        }
        requireAllowed(normalized, remoteAddress, LoginAttemptStore.Outcome.SUCCESS);
        AccountCredentialsResult credentials = account.orElseThrow();
        return loginTokenService.issue(credentials.userId(), credentials.authVersion(), rememberMe);
    }

    private LoginAttemptStore.Evaluation requireAllowed(String email, String remoteAddress, LoginAttemptStore.Outcome outcome) {
        LoginAttemptStore.Evaluation result = loginAttemptStore.evaluate(email, remoteAddress, outcome);
        if (!result.retryAfter().isZero()) throw new AuthException(AuthErrorCode.LOGIN_RATE_LIMITED, result.retryAfter());
        return result;
    }
}
