package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.TokenPairResult;
import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.RefreshTokenStore;
import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.domain.RefreshToken;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RefreshTokenService {
    private final RefreshTokenStore refreshTokenStore;
    private final AuthQueryRepository authQueryRepository;
    private final AccessTokenIssuer accessTokenIssuer;

    public RefreshTokenService(RefreshTokenStore refreshTokenStore, AuthQueryRepository authQueryRepository, AccessTokenIssuer accessTokenIssuer) {
        this.refreshTokenStore = refreshTokenStore;
        this.authQueryRepository = authQueryRepository;
        this.accessTokenIssuer = accessTokenIssuer;
    }

    public void logout(String rawToken) {
        // 쿠키가 없거나 형식이 잘못돼도 브라우저 정리는 허용한다.
        // 정상 형식이면 현재/이전 토큰의 소유 확인과 폐기를 저장소가 원자적으로 수행한다.
        RefreshToken.parse(rawToken).ifPresent(token -> refreshTokenStore.revoke(token.sessionId(), token.digest()));
    }

    public TokenPairResult refresh(String rawToken) {
        RefreshToken current = RefreshToken.parse(rawToken)
                .orElseThrow(() -> new AuthException(AuthErrorCode.REFRESH_TOKEN_INVALID));
        String digest = current.digest();
        RefreshTokenStore.SessionResult inspected = requireActive(refreshTokenStore.inspect(current.sessionId(), digest));
        Optional<AuthenticatedAccount> account = authQueryRepository.findActiveAccount(inspected.userId());
        if (account.isEmpty() || account.orElseThrow().authVersion() != inspected.authVersion()) {
            // DB 버전 불일치만으로 거절한다. Redis 정리 성공에 전체 로그인 차단을 의존하지 않는다.
            throw new AuthException(AuthErrorCode.REFRESH_TOKEN_INVALID);
        }
        // DB 확인·서명 실패 시에는 현재 토큰을 소비하지 않는다.
        AccessTokenIssuer.IssuedAccessToken access = accessTokenIssuer.issue(inspected.userId(), inspected.authVersion());
        RefreshToken next = current.next();
        // inspect 이후의 동시 요청·재사용·폐기도 여기서 다시 확인한다.
        RefreshTokenStore.SessionResult rotated = requireActive(refreshTokenStore.rotate(current.sessionId(), digest, next.digest()));
        if (rotated.userId() != inspected.userId() || rotated.authVersion() != inspected.authVersion()
                || rotated.rememberMe() != inspected.rememberMe()) {
            throw new IllegalStateException("Refresh session account changed");
        }
        return new TokenPairResult(access, next.value(), rotated.expiresIn(), rotated.rememberMe());
    }

    private RefreshTokenStore.SessionResult requireActive(RefreshTokenStore.SessionResult result) {
        return switch (result.status()) {
            case ACTIVE -> result;
            case INVALID -> throw new AuthException(AuthErrorCode.REFRESH_TOKEN_INVALID);
            case REUSED -> throw new AuthException(AuthErrorCode.REFRESH_TOKEN_REUSED);
        };
    }
}
