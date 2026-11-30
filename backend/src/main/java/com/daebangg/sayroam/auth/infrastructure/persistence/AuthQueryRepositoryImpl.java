package com.daebangg.sayroam.auth.infrastructure.persistence;

import com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult;
import com.daebangg.sayroam.auth.application.dto.SocialAccountResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.user.domain.SocialProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.function.Supplier;

@Repository
@RequiredArgsConstructor
public class AuthQueryRepositoryImpl implements AuthQueryRepository {
    private final AuthQueryJpaRepository authQueryJpaRepository;
    private final JpaAccountPersistenceFailures jpaAccountPersistenceFailures;

    @Override
    public boolean emailExists(String normalizedEmail) {
        // 기존 이메일 동등 비교는 NULL을 찾지 않는다. 파생 쿼리는 NULL 입력을 IS NULL로 바꾼다.
        return normalizedEmail != null
                && read(() -> authQueryJpaRepository.existsByEmail(normalizedEmail), AuthErrorCode.AUTHENTICATION_UNAVAILABLE);
    }

    @Override
    public Optional<AccountCredentialsResult> findActiveCredentials(String normalizedEmail) {
        return read(() -> authQueryJpaRepository.findActiveCredentials(normalizedEmail), AuthErrorCode.AUTHENTICATION_UNAVAILABLE);
    }

    @Override
    public Optional<AuthenticatedAccount> findActiveAccount(long userId) {
        return read(() -> authQueryJpaRepository.findActiveAccount(userId), AuthErrorCode.AUTHENTICATION_UNAVAILABLE);
    }

    @Override
    public Optional<VerifiedAccountResult> findActiveVerifiedAccount(long userId) {
        return read(() -> authQueryJpaRepository.findActiveVerifiedAccount(userId), AuthErrorCode.AUTHENTICATION_UNAVAILABLE);
    }

    @Override
    public Optional<SocialAccountResult> findActiveSocialAccount(SocialProvider provider, String providerUserId) {
        return read(() -> authQueryJpaRepository.findActiveSocialAccount(provider, providerUserId), AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE);
    }

    @Override
    public Optional<SocialAccountResult> findActiveSocialAccountByEmail(String normalizedEmail) {
        return read(() -> authQueryJpaRepository.findActiveSocialAccountByEmail(normalizedEmail), AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE);
    }

    private <T> T read(Supplier<T> query, AuthErrorCode unavailable) {
        try {
            return query.get();
        } catch (RuntimeException exception) {
            if (jpaAccountPersistenceFailures.isUnavailable(exception)) {
                throw new AuthException(unavailable, exception);
            }
            throw exception;
        }
    }
}
