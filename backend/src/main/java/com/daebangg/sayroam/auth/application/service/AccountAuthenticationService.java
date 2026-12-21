package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountAuthenticationService {
    private final AuthQueryRepository authQueryRepository;

    public AuthenticatedAccount ensureActive(long userId, long authVersion) {
        AuthenticatedAccount account = authQueryRepository.findActiveAccount(userId)
                .orElseThrow(() -> new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED));
        if (authVersion < 0 || account.authVersion() != authVersion) {
            throw new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED);
        }
        return account;
    }
}
